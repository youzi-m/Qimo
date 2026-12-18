package com.qimo.parser;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.constant.QuestionTypeConstant;
import com.qimo.common.exception.BaseException;
import com.qimo.parser.DocxTextReader.Line;
import com.qimo.pojo.dto.QuestionCandidateDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DOCX 填空题解析器。
 * <p>空位由连续下划线或成对括号标出；括号里写的内容就是这一空的内联答案，
 * 内联答案优先，{@code 答案：} 行只给没有内联答案的空位按顺序补答案。
 * <p>同 {@link ChooseParser} 一样按题号切题、按章节标题区分题型区域；
 * 不属于本次题型的题块整块跳过并计入 skipCount，不追究块内的格式问题。
 * <p>本类不查数据库、不改任务状态，只负责把文件流变成候选题列表。
 */
@Slf4j
@Component
public class FillParser implements DocxQuestionParser {

    /** 区块标题，例如「一、填空题」。带题型词时直接成立，其余要下一段是题号才成立。 */
    private static final Pattern SECTION = Pattern.compile("^[一二三四五六七八九十]+\\s*[、.．]");
    /** 章节标题里表示「填空题」的词。 */
    private static final String[] FILL_WORDS = {"填空"};
    /** 章节标题里表示其他题型的词。 */
    private static final String[] OTHER_WORDS = {"选择", "单选", "多选", "不定项", "判断", "简答", "名词解释",
            "计算", "论述", "程序", "案例", "分析", "解答", "应用", "操作", "阅读", "写作", "作图", "证明"};
    /** 题号后面紧跟数字的行，例如「3.15个进程」「23、2007年」。 */
    private static final Pattern NUMBER_THEN_DIGIT = Pattern.compile("^(\\d+)\\s*[.、．](\\d)(.*)$", Pattern.DOTALL);
    /** 题号：「1.」「1、」「（1）」「(1)」；(?!\d) 用来排除「1.5 倍」这种小数开头。 */
    private static final Pattern NUMBER = Pattern.compile(
            "^(?:[（(]\\s*(\\d+)\\s*[）)]|(\\d+)\\s*[.、．](?!\\d))\\s*(.*)$", Pattern.DOTALL);
    /** 选项标记：只用来判断「这是不是选择题块」，不解析选项内容。 */
    private static final Pattern MARK = Pattern.compile("([A-F])\\s*[.、．)）：:]\\s*");
    /** 答案行或解析行：「答案：」「【答案】」「解析：」「【解析】」。 */
    private static final Pattern FIELD = Pattern.compile(
            "^(【答案】|【解析】|答案(?=\\s*[：:])|解析(?=\\s*[：:]))\\s*[：:]?\\s*(.*)$", Pattern.DOTALL);
    /** 答案字母串，供判断题干里的括号答案用（识别选项标记时跳过括号里的内容）。 */
    private static final String LETTERS = "[A-F](?:\\s*[,，、]?\\s*[A-F])*";
    /** 题干里的括号字母答案，例如「（B）」「(AC)」；只在找同段选项分界时跳过。 */
    private static final Pattern INLINE = Pattern.compile("[（(]\\s*(" + LETTERS + ")\\s*[）)]");
    /** 分数标注，如 2分 / 10分 / 2.5分 / 每空2分 / 共10分。 */
    private static final Pattern SCORE = Pattern.compile(
            "^\\s*(?:(?:每空|共|本题|本小题)\\s*)?\\d+(?:\\.\\d+)?\\s*分\\s*$");
    /** 括号内容只有下划线时也算空位（如「（______）」）。 */
    private static final Pattern UNDERSCORES_ONLY = Pattern.compile("_{2,}");
    /** 答案行分隔符：半角 ; 或 |，全角 ；也认。 */
    private static final Pattern ANSWER_SPLIT = Pattern.compile("[;|；]");
    /** 括号内容首尾的排版填充点，例如「··· skew() ···」。 */
    private static final Pattern FILLER_LEADING = Pattern.compile("^(?:[·•‧・…∙⋅]\\s*){2,}");
    private static final Pattern FILLER_TRAILING = Pattern.compile("(?:\\s*[·•‧・…∙⋅]){2,}$");
    /** 规范答案上限，与 question.answer 等列的 varchar(256) 对齐。 */
    private static final int MAX_ANSWER_LENGTH = 256;
    /** 字体颜色 / Word 字符下划线标记出来的答案片段（由 annotate 加在题干文本里）。 */
    private static final char MARK_OPEN = '\uE000';
    private static final char MARK_CLOSE = '\uE001';
    /** 预处理后，标记片段在题干里替换成这个占位符，再统一扫描空位。 */
    private static final char MARK_TOKEN = '\uE002';
    /** 旧版下划线配对启发式：中间文字里出现这些句读标点就不配对（顿号不算）。 */
    private static final String PUNCT = "。，；：？！";
    /** 旧版下划线配对启发式：单个字的连接词不当作内联答案。 */
    private static final String CONNECTORS = "和与或及";

    /**
     * 一段正文的类型标签。和选择题解析器相同的分类顺序：空 → 页码 → 区块标题 → 题号 → 选项 → 答案 → 正文。
     */
    private enum Kind {
        BLANK,
        PAGE,
        SECTION,
        NUMBER,
        OPTION,
        FIELD,
        TEXT
    }

    /** 当前章节与本次上传题型的关系，由章节标题里的题型词决定。 */
    private enum Region {
        /** 标题写明是填空题。 */
        TARGET,
        /** 标题写明是其他题型。 */
        OTHER,
        /** 没有标题，或标题里看不出题型，按题目内容判断。 */
        UNKNOWN
    }

    /** 一道题的两个阶段：题干 → 答案/解析，只能单向往后走。 */
    private enum Phase { STEM, TAIL }

    /** 向注册表声明本类负责填空题。 */
    @Override
    public String questionType() {
        return QuestionTypeConstant.FILL;
    }

    /** 按显式题号切题，返回填空题候选；输入流由调用方关闭。 */
    @Override
    public ParseResult parse(InputStream in) {
        // 1. 读正文：只认字面下划线 / 括号，不使用 Word 的下划线格式位图
        List<Line> lines = DocxTextReader.read(in).lines();
        List<QuestionCandidateDTO> result = new ArrayList<>();
        ParseErrors errors = new ParseErrors();
        Draft draft = null;
        long expected = 1;
        int numberLines = 0;
        int skipCount = 0;
        Region region = Region.UNKNOWN;

        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            String text = line.text();
            String annotated = annotate(line);
            // 跳过空段看下一个非空段，避免区块标题与题号之间夹空行时漏判
            Line next = null;
            for (int j = i + 1; j < lines.size(); j++) {
                if (!lines.get(j).text().isBlank()) {
                    next = lines.get(j);
                    break;
                }
            }
            Kind kind = classify(text, next);
            if (kind == Kind.TEXT) {
                // 「3.15个进程」这种题号后紧跟数字的行，整数部分正是下一个题号时按题号处理
                Matcher digit = NUMBER_THEN_DIGIT.matcher(text);
                Long lead = digit.matches() ? parseLong(digit.group(1)) : null;
                if (lead != null && lead == expected) {
                    text = digit.group(1) + ". " + digit.group(2) + digit.group(3);
                    annotated = text;
                    kind = Kind.NUMBER;
                }
            }
            if (kind == Kind.BLANK || kind == Kind.PAGE) {
                continue;
            }

            if (kind == Kind.SECTION || kind == Kind.NUMBER) {
                if (kind == Kind.NUMBER && draft != null && draft.phase == Phase.STEM
                        && smallerThanExpected(text, expected)) {
                    // 当前题还在写题干时，题号回退（如题干里手打的 1.、2. 条目）并入题干
                    draft.appendStem(annotated);
                    continue;
                }
                if (finish(draft, errors, result, region)) {
                    skipCount++;
                }
                draft = null;
                if (kind == Kind.SECTION) {
                    expected = 1;
                    region = sectionKind(text);
                    continue;
                }
                Matcher number = NUMBER.matcher(annotated);
                number.matches();
                numberLines++;
                String digits = number.group(1) != null ? number.group(1) : number.group(2);
                int n;
                try {
                    n = Integer.parseInt(digits);
                } catch (NumberFormatException ex) {
                    errors.add(line.number(), "题号超出可识别范围");
                    continue;
                }
                // 题号跳号、错号、回退都不报错；入库后题号由 Worker 按文档顺序重新编排
                boolean restarted = n == 1 && expected != 1;
                expected = (long) n + 1;
                draft = new Draft(n, line.number(), restarted);
                String content = number.group(3).strip();
                // 同段里「题干 + A. … B. …」的选项：只置标志，不算题干
                int optionStart = firstOptionIndex(content);
                if (optionStart >= 0) {
                    draft.hasOptionMarker = true;
                    content = content.substring(0, optionStart).strip();
                }
                draft.appendStem(content);
                continue;
            }

            if (draft == null) {
                if (kind == Kind.OPTION && region != Region.OTHER) {
                    errors.add(line.number(), "选项前面找不到题号，无法确定属于哪道题；请给这道题补上题号");
                } else {
                    // 第一个题号之前的内容（试卷标题、姓名栏、答题说明）一律丢弃
                    log.debug("跳过题号前内容，段={}", line.number());
                }
                continue;
            }

            switch (kind) {
                case OPTION -> {
                    if (draft.phase == Phase.TAIL) {
                        draft.errors.add(line.number(), "答案或解析之后不能再出现选项");
                    } else {
                        // 只记「有选项标记」；选择题块整块跳过，不解析选项内容
                        draft.hasOptionMarker = true;
                    }
                }
                case FIELD -> {
                    // 填空题没有选项阶段，题干之后就可以直接写答案 / 解析
                    draft.phase = Phase.TAIL;
                    Matcher field = FIELD.matcher(text);
                    field.matches();
                    String value = field.group(2).strip();
                    if (field.group(1).contains("答案")) {
                        if (draft.rawAnswer != null) {
                            draft.errors.add(line.number(), "答案行重复");
                        } else {
                            draft.rawAnswer = value;
                            draft.answerLine = line.number();
                        }
                    } else if (draft.analysis != null) {
                        draft.errors.add(line.number(), "解析行重复");
                    } else {
                        draft.analysis = value;
                    }
                }
                case TEXT -> {
                    if (draft.phase == Phase.STEM) {
                        draft.appendStem(annotated);
                    } else {
                        draft.errors.add(line.number(), "答案或解析之后出现正文；若是新题，请补题号");
                    }
                }
                default -> throw new IllegalStateException("未处理的段落类型：" + kind);
            }
        }

        // 3. 收尾：收最后一道题，再决定整份是否失败
        if (finish(draft, errors, result, region)) {
            skipCount++;
        }
        if (errors.total > 0) {
            throw new BaseException(CodeEnum.PARSE_FAILED, errors.message());
        }
        if (result.isEmpty()) {
            if (numberLines == 0) {
                throw new BaseException(CodeEnum.PARSE_FAILED,
                        "没有识别到题目，请确认每道题以 1.、2. 开头");
            }
            if (skipCount == numberLines) {
                throw new BaseException(CodeEnum.PARSE_FAILED,
                        "识别到 " + numberLines + " 道题，但没有一道是填空题，"
                                + "请确认上传的题型与文档内容一致");
            }
            throw new BaseException(CodeEnum.PARSE_FAILED,
                    "识别到 " + numberLines + " 道题，但没有一道能找到空位（下划线或括号）");
        }
        return new ParseResult(result, skipCount);
    }

    /**
     * 按固定顺序分类，命中即停：空 → 页码 → 区块标题 → 题号 → 选项 → 答案 → 正文。
     */
    private Kind classify(String text, Line next) {
        if (text.isBlank()) return Kind.BLANK;
        if (DocxTextReader.isPageNumber(text)) return Kind.PAGE;
        if (SECTION.matcher(text).find()
                && ((next != null && NUMBER.matcher(next.text()).matches())
                || sectionKind(text) != Region.UNKNOWN)) {
            return Kind.SECTION;
        }
        if (NUMBER.matcher(text).matches()) return Kind.NUMBER;
        if (MARK.matcher(text).lookingAt()) return Kind.OPTION;
        if (FIELD.matcher(text).matches()) return Kind.FIELD;
        return Kind.TEXT;
    }

    /**
     * 看章节标题里的题型词，判断这个章节与本次上传题型的关系。
     * 「二、填空题」属于本次题型，「一、单项选择题」「三、简答题」属于其他题型；
     * 两种词都有或都没有时判断不了，返回 UNKNOWN，交给题目内容去判断。
     */
    private Region sectionKind(String text) {
        Matcher matcher = SECTION.matcher(text);
        if (!matcher.find()) {
            return Region.UNKNOWN;
        }
        String title = text.substring(matcher.end());
        boolean fill = containsAny(title, FILL_WORDS);
        boolean other = containsAny(title, OTHER_WORDS);
        if (fill == other) {
            return Region.UNKNOWN;
        }
        return fill ? Region.TARGET : Region.OTHER;
    }

    /** 标题里是否出现这组词中的任意一个。 */
    private static boolean containsAny(String text, String[] words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** 题号行里的数字是否小于下一个应出现的题号，即题号回退或重新从 1 开始。 */
    private static boolean smallerThanExpected(String text, long expected) {
        Matcher number = NUMBER.matcher(text);
        if (!number.matches()) {
            return false;
        }
        Long value = parseLong(number.group(1) != null ? number.group(1) : number.group(2));
        return value != null && value < expected;
    }

    /** 转成整数；超出范围时返回 null，不抛异常。 */
    private static Long parseLong(String digits) {
        if (digits == null) {
            return null;
        }
        try {
            return Long.valueOf(digits);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 找「题干 | 选项」的分界：必须同时看到 A 和 B 两个标记，才认定这段含选项。
     * 这样「见附录 B. 说明」「参见附录 A. 表格」这类正文不会被误切开。
     */
    private int firstOptionIndex(String text) {
        List<int[]> inline = inlineRanges(text);
        Matcher mark = MARK.matcher(text);
        int aStart = -1;
        while (mark.find()) {
            if (insideAny(inline, mark.start())) {
                continue;
            }
            char key = mark.group(1).charAt(0);
            if (aStart < 0) {
                if (key != 'A') {
                    return -1;
                }
                aStart = mark.start();
            } else if (key == 'B') {
                return aStart;
            }
        }
        return -1;
    }

    /** 记录括号字母答案的字符区间，例如（B）或(AC)，避免把里面的字母当选项标记。 */
    private List<int[]> inlineRanges(String text) {
        List<int[]> ranges = new ArrayList<>();
        Matcher inline = INLINE.matcher(text);
        while (inline.find()) {
            ranges.add(new int[]{inline.start(), inline.end()});
        }
        return ranges;
    }

    /** 判断字符是否为 ASCII 字母或数字。 */
    private static boolean isAsciiWord(int codePoint) {
        return (codePoint >= '0' && codePoint <= '9')
                || (codePoint >= 'A' && codePoint <= 'Z')
                || (codePoint >= 'a' && codePoint <= 'z');
    }

    /** 判断某个下标是否落在任一区间内。 */
    private boolean insideAny(List<int[]> ranges, int index) {
        for (int[] range : ranges) {
            if (index >= range[0] && index < range[1]) {
                return true;
            }
        }
        return false;
    }

    /** 扫描结果：抹掉内联答案后的题干 + 每个空的内联答案（没有就 null）。 */
    private record BlankScan(String stem, List<String> inline) {
    }

    /** 颜色 / Word 字符下划线标记的文本片段，在 scanBlanks 前先包上哨兵字符。 */
    private static String annotate(Line line) {
        String text = line.text();
        if (line.marked() == null || line.marked().isEmpty()) {
            return text;
        }
        BitSet inParen = new BitSet(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '（' || c == '(') {
                int close = findClosing(text, i);
                if (close > i) {
                    inParen.set(i, close + 1);
                    i = close + 1;
                    continue;
                }
            }
            i++;
        }
        StringBuilder out = new StringBuilder(text.length() + 8);
        boolean open = false;
        for (int j = 0; j < text.length(); j++) {
            boolean marked = line.marked().get(j) && !inParen.get(j);
            if (marked && !open) {
                out.append(MARK_OPEN);
            } else if (!marked && open) {
                out.append(MARK_CLOSE);
            }
            out.append(text.charAt(j));
            open = marked;
        }
        if (open) {
            out.append(MARK_CLOSE);
        }
        return out.toString();
    }

    /** 标记片段换成 token 后的文本 + 按出现顺序排列的内联答案。 */
    private record MarkedSplit(String text, List<String> answers) {
    }

    /** 旧版启发式配对出来的一组空位：结束下标 + 每个空的答案。 */
    private record UnderscorePair(int end, List<String> answers) {
    }

    /**
     * 把颜色 / Word 下划线标记的片段（含紧贴它的字面空位下划线）替换成 MARK_TOKEN。
     * 标记片段的文字先 strip，空片段忽略。
     */
    private static MarkedSplit extractMarked(String stem) {
        StringBuilder text = new StringBuilder();
        List<String> answers = new ArrayList<>();
        int i = 0;
        int n = stem.length();
        while (i < n) {
            char c = stem.charAt(i);
            if (c == '_') {
                int runEnd = i;
                while (runEnd < n && stem.charAt(runEnd) == '_') {
                    runEnd++;
                }
                if (runEnd - i >= 2 && runEnd < n && stem.charAt(runEnd) == MARK_OPEN) {
                    int close = stem.indexOf(MARK_CLOSE, runEnd + 1);
                    if (close > runEnd) {
                        String content = stem.substring(runEnd + 1, close).strip();
                        if (!content.isEmpty()) {
                            text.append(MARK_TOKEN);
                            answers.add(content);
                            i = afterMarked(stem, close + 1);
                            continue;
                        }
                    }
                }
                text.append(stem, i, runEnd);
                i = runEnd;
                continue;
            }
            if (c == MARK_OPEN) {
                int close = stem.indexOf(MARK_CLOSE, i + 1);
                if (close < 0) {
                    i++;
                    continue;
                }
                String content = stem.substring(i + 1, close).strip();
                if (!content.isEmpty()) {
                    text.append(MARK_TOKEN);
                    answers.add(content);
                    i = afterMarked(stem, close + 1);
                    continue;
                }
                i = close + 1;
                continue;
            }
            if (c == MARK_CLOSE) {
                i++;
                continue;
            }
            text.append(c);
            i++;
        }
        return new MarkedSplit(text.toString(), answers);
    }

    /** 标记片段后面紧跟的下划线组也属于这个空位（至少 2 个才吸收）。 */
    private static int afterMarked(String stem, int from) {
        int end = from;
        while (end < stem.length() && stem.charAt(end) == '_') {
            end++;
        }
        return end - from >= 2 ? end : from;
    }

    /**
     * 旧版启发式：只用于没有颜色、没有 Word 下划线格式的字面下划线夹文字。
     * 相邻两组下划线中间的 mid 非空、不含 。，；：？！、不是单字 和/与/或/及，
     * 就合成一个内联答案；顿号拆成多个空。返回起点 → (结束下标, 答案列表)。
     */
    private static Map<Integer, UnderscorePair> pairUnderscores(String text) {
        List<int[]> groups = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '（' || c == '(') {
                int close = findClosing(text, i);
                if (close > i) {
                    i = close + 1;
                    continue;
                }
            }
            if (c == '_') {
                int j = i;
                while (j < text.length() && text.charAt(j) == '_') {
                    j++;
                }
                if (j - i >= 2) {
                    groups.add(new int[]{i, j});
                }
                i = j;
                continue;
            }
            i++;
        }
        Map<Integer, UnderscorePair> pairs = new HashMap<>();
        int gi = 0;
        while (gi < groups.size()) {
            int[] g1 = groups.get(gi);
            if (gi + 1 < groups.size()) {
                int[] g2 = groups.get(gi + 1);
                String mid = text.substring(g1[1], g2[0]).strip();
                if (isUnderscoreInline(mid)) {
                    pairs.put(g1[0], new UnderscorePair(g2[1], splitUnderscoreAnswer(mid)));
                    gi += 2;
                    continue;
                }
            }
            gi++;
        }
        return pairs;
    }

    /** 旧版启发式：mid 非空、无句读标点（顿号不算）、不是单字连接词；不能含颜色标记 token。 */
    private static boolean isUnderscoreInline(String mid) {
        if (mid.isEmpty() || mid.indexOf(MARK_TOKEN) >= 0) {
            return false;
        }
        if (mid.codePoints().noneMatch(Character::isLetterOrDigit)) {
            // 「______、______」这种只有顿号/空白的间隔不能当答案，仍算两个空位
            return false;
        }
        for (int i = 0; i < mid.length(); i++) {
            if (PUNCT.indexOf(mid.charAt(i)) >= 0) {
                return false;
            }
        }
        return !(mid.length() == 1 && CONNECTORS.indexOf(mid.charAt(0)) >= 0);
    }

    /** 旧版顿号拆空：`A、B` → [A, B]；全是空项时回退为原文。 */
    private static List<String> splitUnderscoreAnswer(String text) {
        List<String> out = new ArrayList<>();
        for (String part : text.split("、", -1)) {
            String value = part.strip();
            if (!value.isEmpty()) {
                out.add(value);
            }
        }
        if (out.isEmpty()) {
            out.add(text);
        }
        return out;
    }

    /**
     * 题干扫描：按出现顺序找出所有空位，同时把内联答案抹成占位。
     * <ul>
     *   <li>连续 2 个及以上下划线 = 普通空位；黑色字面下划线夹文字时按旧版启发式配对。</li>
     *   <li>红色 / Word 字符下划线标记的片段 = 带内联答案的空位；紧贴它的字面空位下划线一起吸收。</li>
     *   <li>括号按嵌套层数配对，括号内容按原规则判空 / 分数 / 内联答案。</li>
     * </ul>
     */
    private static BlankScan scanBlanks(String stem) {
        List<String> inline = new ArrayList<>();
        StringBuilder normalized = new StringBuilder();
        MarkedSplit split = extractMarked(stem);
        String text = split.text();
        Map<Integer, UnderscorePair> pairs = pairUnderscores(text);
        int tokenIndex = 0;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == MARK_TOKEN) {
                if (tokenIndex < split.answers().size()) {
                    inline.add(split.answers().get(tokenIndex));
                }
                tokenIndex++;
                normalized.append("（ ）");
                i++;
                continue;
            }
            if (c == '_') {
                int j = i;
                while (j < text.length() && text.charAt(j) == '_') {
                    j++;
                }
                if (j - i < 2) {
                    normalized.append(text, i, j);
                    i = j;
                    continue;
                }
                UnderscorePair pair = pairs.get(i);
                if (pair != null) {
                    for (int k = 0; k < pair.answers().size(); k++) {
                        if (k > 0) {
                            normalized.append('、');
                        }
                        inline.add(pair.answers().get(k));
                        normalized.append("（ ）");
                    }
                    i = pair.end();
                    continue;
                }
                inline.add(null);
                normalized.append(text, i, j);
                i = j;
                continue;
            }
            if (c == '（' || c == '(') {
                int close = findClosing(text, i);
                if (close < 0) {
                    normalized.append(c);
                    i++;
                    continue;
                }
                String content = stripFiller(text.substring(i + 1, close));
                if (content.isEmpty() || UNDERSCORES_ONLY.matcher(content).matches()) {
                    inline.add(null);
                    normalized.append(c).append(' ').append(text.charAt(close));
                } else if (SCORE.matcher(content).matches()) {
                    normalized.append(text, i, close + 1);
                } else {
                    inline.add(content);
                    normalized.append(c).append(' ').append(text.charAt(close));
                }
                i = close + 1;
                continue;
            }
            normalized.append(c);
            i++;
        }
        return new BlankScan(normalized.toString().strip(), inline);
    }

    /** 嵌套括号配对：左括号加一层，右括号减一层，减到 0 就是配对的右括号。 */
    private static int findClosing(String s, int open) {
        int depth = 1;
        for (int i = open + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '（' || c == '(') {
                depth++;
            } else if (c == '）' || c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** 去括号内容首尾的填充点：`··· skew() ···` → `skew()`；中间不动。 */
    private static String stripFiller(String text) {
        String s = text.strip();
        while (true) {
            String before = s;
            s = FILLER_LEADING.matcher(s).replaceFirst("").strip();
            s = FILLER_TRAILING.matcher(s).replaceFirst("").strip();
            if (s.equals(before)) {
                return s;
            }
        }
    }

    /**
     * 收题：判定是否属于填空题，解析标准答案并校验，合格就加入候选列表。
     *
     * @return true 表示这一块被当作非目标题型跳过，计入 skipCount；报错和成功返回 false
     */
    private boolean finish(Draft draft, ParseErrors errors, List<QuestionCandidateDTO> result,
                           Region region) {
        if (draft == null) {
            return false;
        }
        BlankScan scan = scanBlanks(draft.stem);
        boolean fillBlock = !draft.hasOptionMarker && !scan.inline().isEmpty();

        if (!fillBlock) {
            if (region == Region.TARGET && !draft.numberRestarted) {
                draft.errors.add(draft.firstLine, draft.hasOptionMarker
                        ? "填空题区域内出现了选项标记，这道题不是填空题"
                        : "这道题在填空题区域内，但没有找到空位（下划线或空括号）");
                errors.merge(draft.errors);
                return false;
            }
            log.debug("忽略非目标题型，题号={}", draft.number);
            return true;
        }
        if (region == Region.OTHER) {
            log.debug("忽略其他题型区域内的题块，题号={}", draft.number);
            return true;
        }

        if (scan.stem().isBlank()) {
            draft.errors.add(draft.firstLine, "题干不能为空");
        }

        // 1. 内联答案是哪些空
        List<String> slots = new ArrayList<>(scan.inline());
        List<Integer> need = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) == null) {
                need.add(i);
            }
        }

        // 2. 答案行只补 need 里的空：段少 -> 待补，段多 -> 报错
        if (draft.rawAnswer != null && !draft.rawAnswer.isBlank()) {
            if (need.isEmpty()) {
                draft.errors.add(draft.answerLine, "答案行多余：所有空已经在括号里给出了答案");
            } else {
                String[] parts = ANSWER_SPLIT.split(draft.rawAnswer, -1);
                if (parts.length > need.size()) {
                    draft.errors.add(draft.answerLine, "答案行有 " + parts.length
                            + " 段，但题干只有 " + need.size() + " 个空需要答案行");
                } else {
                    for (int i = 0; i < parts.length; i++) {
                        String value = parts[i].strip();
                        if (!value.isEmpty()) {
                            slots.set(need.get(i), value);
                        }
                    }
                }
            }
        }

        // 3. 内联答案不能含 |；拼规范答案
        for (String value : slots) {
            if (value != null && value.contains("|")) {
                draft.errors.add(draft.firstLine, "括号里的答案不能含半角竖线 |");
            }
        }
        String standardAnswer = null;
        StringBuilder joined = new StringBuilder();
        boolean hasAny = false;
        for (int i = 0; i < slots.size(); i++) {
            if (i > 0) {
                joined.append('|');
            }
            String value = slots.get(i);
            if (value != null) {
                joined.append(value);
                if (!value.isEmpty()) {
                    hasAny = true;
                }
            }
        }
        if (hasAny) {
            standardAnswer = joined.toString();
            int length = standardAnswer.codePointCount(0, standardAnswer.length());
            if (length > MAX_ANSWER_LENGTH) {
                draft.errors.add(draft.answerLine > 0 ? draft.answerLine : draft.firstLine,
                        "答案不能超过 " + MAX_ANSWER_LENGTH + " 个字符");
            }
        }

        if (draft.errors.total > 0) {
            errors.merge(draft.errors);
            return false;
        }
        result.add(QuestionCandidateDTO.builder()
                .firstLine(draft.firstLine)
                .stem(scan.stem())
                .options(List.of())
                .rawAnswer(standardAnswer)
                .analysis(draft.analysis)
                .build());
        return false;
    }

    /** 一道题的草稿：从题号开始收集，收题时一次性校验。 */
    private static final class Draft {
        private final int number;                 // 题号
        private final int firstLine;              // 起始段号，报错时指位置
        private final boolean numberRestarted;    // 题号是否在这里重新从 1 开始
        private final ParseErrors errors = new ParseErrors();  // 本题自己的错误
        private Phase phase = Phase.STEM;         // 当前阶段
        private String stem = "";                 // 题干，可跨段
        private String rawAnswer;                 // 答案行原文，未拆段
        private String analysis;                  // 解析，可为空
        private int answerLine;                   // 答案所在段号
        private boolean hasOptionMarker;          // 是否出现过选项标记（选择题块）

        /** 以题号段落作为候选题起点。 */
        private Draft(int number, int firstLine, boolean numberRestarted) {
            this.number = number;
            this.firstLine = firstLine;
            this.numberRestarted = numberRestarted;
        }

        /** 拼接跨段题干，只在英文或数字相邻时补一个空格。 */
        private void appendStem(String text) {
            if (text.isEmpty()) {
                return;
            }
            if (!stem.isEmpty()) {
                int left = stem.codePointBefore(stem.length());
                int right = text.codePointAt(0);
                if (isAsciiWord(left) || isAsciiWord(right)) {
                    stem += " ";
                }
            }
            stem += text;
        }
    }

    private static final class ParseErrors {
        private final List<String> items = new ArrayList<>(5);
        private int total;

        /** 统计所有问题，只保留前五条详情。 */
        private void add(int line, String message) {
            total++;
            if (items.size() < 5) {
                items.add("第 " + line + " 段：" + message);
            }
        }

        /** 合并目标题的错误，保留真实总数。 */
        private void merge(ParseErrors other) {
            total += other.total;
            for (String item : other.items) {
                if (items.size() == 5) {
                    break;
                }
                items.add(item);
            }
        }

        /** 生成不超过 500 字符的提示，并注明省略数量。 */
        private String message() {
            String header = "文档格式不符合要求，请按模板修改后重新上传：";
            for (int shown = items.size(); shown >= 0; shown--) {
                StringBuilder text = new StringBuilder(header);
                for (int i = 0; i < shown; i++) {
                    text.append('\n').append(items.get(i));
                }
                if (shown < total) {
                    text.append("\n\n另有 ").append(total - shown)
                            .append(" 处问题未列出，修完以上后重新上传可继续检查。");
                }
                if (text.codePointCount(0, text.length()) <= 500) {
                    return text.toString();
                }
            }
            return header;
        }
    }
}
