package com.qimo.parser;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.constant.QuestionTypeConstant;
import com.qimo.common.exception.BaseException;
import com.qimo.parser.ParseResult;
import com.qimo.pojo.dto.QuestionCandidateDTO;
import com.qimo.pojo.vo.OptionVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLvl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTNumLvl;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DOCX 选择题解析器。
 * <p>只认显式标记，不做归属推断：题号决定一道题从哪开始，选项标记决定哪些是选项，
 * 答案行和括号答案决定标准答案。
 * <p>读取阶段吃掉 Word 的排版习惯：自动编号还原成文字，表格和文本框读出文字，图片跳过，
 * 这些都不导致失败。校验只针对选择题：选择题内容对不上时收集成错误并整份拒绝，
 * 不生成「看起来成功、实际错位」的题库；题型不符的题目整块跳过，不追究其中的格式问题。
 * <p>本类不查数据库、不改任务状态，只负责把文件流变成候选题列表。
 */
@Slf4j
@Component
public class DocxParser implements DocxQuestionParser {
    /** 独立成行的页码，例如「第 2 页」「2/5」，整行只有页码时忽略。 */
    private static final Pattern PAGE = Pattern.compile("(?:第\\s*\\d+\\s*页|共\\s*\\d+\\s*页|\\d+\\s*/\\s*\\d+)");
    /** 区块标题，例如「一、单项选择题」。带题型词时直接成立，其余要下一段是题号才成立。 */
    private static final Pattern SECTION = Pattern.compile("^[一二三四五六七八九十]+\\s*[、.．]");
    /** 章节标题里表示「选择题」的词。 */
    private static final String[] CHOICE_WORDS = {"选择", "单选", "多选", "不定项"};
    /** 章节标题里表示其他题型的词。 */
    private static final String[] OTHER_WORDS = {"判断", "填空", "简答", "名词解释", "计算", "论述", "程序",
            "案例", "分析", "解答", "应用", "操作", "阅读", "写作", "作图", "证明"};
    /** 题号后面紧跟数字的行，例如「3.15个进程」「23、2007年」。 */
    private static final Pattern NUMBER_THEN_DIGIT = Pattern.compile("^(\\d+)\\s*[.、．](\\d)(.*)$", Pattern.DOTALL);
    /** 题号：「1.」「1、」「（1）」「(1)」；(?!\d) 用来排除「1.5 倍」这种小数开头。 */
    private static final Pattern NUMBER = Pattern.compile(
            "^(?:[（(]\\s*(\\d+)\\s*[）)]|(\\d+)\\s*[.、．](?!\\d))\\s*(.*)$", Pattern.DOTALL);
    /** 选项标记：「A.」「A、」「A．」「A)」「A）」「A:」「A：」，一段里可能出现多个。 */
    private static final Pattern MARK = Pattern.compile("([A-F])\\s*[.、．)）：:]\\s*");
    /** 看起来是答案或解析的正文，用来避免把没写前缀的答案并进选项内容。 */
    private static final Pattern ANSWER_LIKE = Pattern.compile("答案|故选|应选|(?:所以|因此)选|解析\\s*[：:】]");
    /** 答案行或解析行：「答案：」「【答案】」「解析：」「【解析】」。 */
    private static final Pattern FIELD = Pattern.compile(
            "^(【答案】|【解析】|答案(?=\\s*[：:])|解析(?=\\s*[：:]))\\s*[：:]?\\s*(.*)$", Pattern.DOTALL);
    /** 答案字母串，允许 AC、A,C、A、C 等写法，供下方两个正则复用。 */
    private static final String LETTERS = "[A-F](?:\\s*[,，、]?\\s*[A-F])*";
    /** 校验独立答案行的取值，例如「B」「AC」「A,C」。 */
    private static final Pattern ANSWER = Pattern.compile(LETTERS);
    /** 题干里的括号答案，例如「（B）」「(AC)」「（ B ）」。 */
    private static final Pattern INLINE = Pattern.compile("[（(]\\s*(" + LETTERS + ")\\s*[）)]");
    /** 填空空位：连续下划线，或空括号，用来判定填空题。 */
    private static final Pattern BLANK_SLOT = Pattern.compile("_{2,}|[（(][\\s　]*[）)]");
    /** G～Z 的选项标记，出现即说明选项超过六个。 */
    private static final Pattern EXTRA_MARK = Pattern.compile("[G-Z]\\s*[.、．)）：:]");
    /** 选项末尾的排版填充符，如「···」「……」，「短作业优先···」要清掉。 */
    private static final Pattern FILLER = Pattern.compile("(?:[·•‧・]{2,}|…{2,}|\\.{3,})\\s*$");
    /** Word 正文的 XML 命名空间，用于在段落里查文本框和图片。 */
    private static final String WORD_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    /** 限制解压膨胀比，防止恶意 DOCX 撑爆内存。 */
    static {
        ZipSecureFile.setMinInflateRatio(0.01);
    }

    /**
     * 一段正文的类型标签。`classify()` 给每段贴一个标签，主循环按标签决定
     * 是跳过、切题，还是拼进题干、选项或答案。判断只写一次，后面不再重复识别。
     */
    private enum Kind {
        /** 空段，忽略。 */
        BLANK,
        /** 独立成行的页码，如「第 2 页」「2/5」，忽略。 */
        PAGE,
        /** 区块标题，如「一、单项选择题」；必须紧接下一段题号才成立，否则按正文处理。 */
        SECTION,
        /** 题号，如「1.」「1、」「（1）」，一道题从这里开始。 */
        NUMBER,
        /** 选项标记，如「A.」「B、」「C）」，一段里可能有多个。 */
        OPTION,
        /** 答案行或解析行，如「答案：B」「【解析】…」。 */
        FIELD,
        /** 其余正文：题干、无标记的续行、无法识别的行。 */
        TEXT
    }
    /** 一道题的三个阶段：题干 → 选项 → 答案/解析，只能单向往后走。 */
    private enum Phase { STEM, OPTIONS, TAIL }
    /** 题目类型，由块内内容判定，不参考章节标题。 */
    private enum BlockType { CHOICE, FILL, OTHER }
    /** 当前章节与本次上传题型的关系，由章节标题里的题型词决定。 */
    private enum Region {
        /** 标题写明属于本次上传的题型。 */
        TARGET,
        /** 标题写明属于其他题型。 */
        OTHER,
        /** 没有标题，或标题里看不出题型，按题目内容判断。 */
        UNKNOWN
    }
    /** 摊平后的一段正文：段号从 1 起，text 已去首尾空白并统一全角空格。 */
    private record Line(int number, String text) {}

    /** 向注册表声明本类负责选择题。 */
    @Override
    public String questionType() {
        return QuestionTypeConstant.CHOICE;
    }

    /** 按显式题号切题，返回选择题候选；输入流由调用方关闭。 */
    @Override
    public ParseResult parse(InputStream in) {
        // 1. 把正文摊平成「段号 + 文本」，同时记下哪些段带下划线
        BitSet underlined = new BitSet();
        List<Line> lines = readParagraphs(in, underlined);
        List<QuestionCandidateDTO> result = new ArrayList<>();
        ParseErrors errors = new ParseErrors();
        Draft draft = null;      // 正在拼的那道题，遇到题号才新建
        long expected = 1;       // 下一题应有的编号，用于查跳号和回退
        int numberLines = 0;     // 读到几个题号，用来区分「没题号」和「有题号但没选项」
        int skipCount = 0;       // 因题型不符被跳过的题块数，不含解析失败项
        Region region = Region.UNKNOWN; // 当前章节是否属于本次上传题型，遇到章节标题时更新

        // 2. 逐段分类，按题号切题，把内容拼进当前这道题
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            String text = line.text();
            // 前瞻跳过空段，避免区块标题与题号之间夹空行时漏判
            Line next = null;
            for (int j = i + 1; j < lines.size(); j++) {
                if (!lines.get(j).text().isBlank()) {
                    next = lines.get(j);
                    break;
                }
            }
            Kind kind = classify(text, next);
            if (kind == Kind.TEXT) {
                // 「3.15个进程」这种题号后紧跟数字的行，整数部分正是下一个题号时按题号处理，
                // 题干从后面的数字开始；其余情况仍按正文处理，避免把「1.5 倍」当成题号
                Matcher digit = NUMBER_THEN_DIGIT.matcher(text);
                Long lead = digit.matches() ? parseLong(digit.group(1)) : null;
                if (lead != null && lead == expected) {
                    text = digit.group(1) + ". " + digit.group(2) + digit.group(3);
                    kind = Kind.NUMBER;
                }
            }
            if (kind == Kind.BLANK || kind == Kind.PAGE) {
                continue;
            }
            if (kind == Kind.SECTION || kind == Kind.NUMBER) {
                if (kind == Kind.NUMBER && draft != null && draft.phase == Phase.STEM
                        && draft.options.isEmpty() && smallerThanExpected(text, expected)) {
                    // 当前题还在写题干，这时出现一个对不上顺序的小题号（如 1.、2.），
                    // 多半是题干里的条目而不是新题：并入题干，不打断这道题
                    draft.appendStem(text);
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
                Matcher number = NUMBER.matcher(text);
                number.matches();
                numberLines++;
                String digits = number.group(1);
                if (digits == null) {
                    digits = number.group(2);
                }
                int n;
                try {
                    n = Integer.parseInt(digits);
                } catch (NumberFormatException ex) {
                    errors.add(line.number(), "题号超出可识别范围");
                    continue;
                }
                // 题号跳号、错号、回退都不算错误：每遇到一个题号就开始新的一道题，
                // 入库后题号由 Worker 按文档顺序重新编排
                boolean restarted = n == 1 && expected != 1;
                expected = (long) n + 1;
                draft = new Draft(n, line.number(), restarted);
                draft.underlined = underlined.get(line.number());

                // 首个选项标记就是同段题干的分界，括号答案里的字母不算标记。
                String content = number.group(3).strip();
                int optionStart = firstOptionIndex(content);
                if (optionStart >= 0) {
                    draft.appendStem(content.substring(0, optionStart).strip());
                    draft.hasOptionMarker = true;
                    draft.phase = Phase.OPTIONS;
                    scanOptions(new Line(line.number(), content.substring(optionStart)), draft);
                } else {
                    draft.appendStem(content);
                }
                continue;
            }
            if (draft == null) {
                if (kind == Kind.OPTION && region != Region.OTHER) {
                    // 选项前面找不到题号，无法确定属于哪道题；直接丢弃会让一道选择题凭空消失
                    errors.add(line.number(), "选项前面找不到题号，无法确定属于哪道题；请给这道题补上题号");
                } else {
                    // 第一个题号之前的内容（试卷标题、姓名栏、答题说明）一律丢弃
                    log.debug("跳过题号前内容，段={}", line.number());
                }
                continue;
            }
            switch (kind) {
                case OPTION -> {
                    draft.hasOptionMarker = true;
                    if (draft.phase == Phase.TAIL) {
                        draft.errors.add(line.number(), "答案或解析之后不能再出现选项");
                    } else {
                        draft.phase = Phase.OPTIONS;
                        scanOptions(line, draft);
                    }
                }
                case FIELD -> {
                    if (draft.phase == Phase.STEM) {
                        draft.errors.add(line.number(), "答案或解析不能出现在选项之前");
                        continue;
                    }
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
                        draft.appendStem(text);
                        draft.underlined |= underlined.get(line.number());
                    } else if (draft.phase == Phase.OPTIONS) {
                        if (EXTRA_MARK.matcher(text).lookingAt()) {
                            // 独立成段的 G～Z 标记，同样说明选项超过六个
                            draft.errors.add(line.number(), "选择题最多六个选项（A～F）");
                        } else if (ANSWER_LIKE.matcher(text).find()) {
                            // 没写「答案：」前缀的答案或解析，不能并进选项内容里
                            draft.errors.add(line.number(), "选项区出现了答案或解析内容；"
                                    + "请补上「答案：」前缀，或删除这一行");
                        } else {
                            // 选项太长被换行拆开：没有标记的后半句并入上一个选项
                            draft.appendToLastOption(text);
                        }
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
                        "识别到 " + numberLines + " 道题，但没有一道是选择题，"
                                + "请确认上传的题型与文档内容一致");
            }
            throw new BaseException(CodeEnum.PARSE_FAILED,
                    "识别到 " + numberLines + " 道题，但没有一道能组成 A～F 选项；"
                            + "若题干与选项写在同一段，请把它们分成两段");
        }
        return new ParseResult(result, skipCount);
    }

    /**
     * 按正文顺序读出每一段文字。表格按行拼接、文本框读出内部文字、图片跳过、
     * Word 自动编号还原成文字；读取阶段不因为排版抛出异常。
     */
    private List<Line> readParagraphs(InputStream in, BitSet underlined) {
        List<Line> lines = new ArrayList<>();
        Map<BigInteger, Long> numberCounters = new HashMap<>();
        try (XWPFDocument document = new XWPFDocument(in, false)) {
            int number = 0;
            for (IBodyElement element : document.getBodyElements()) {
                number++;
                // 表格按行读：同一行各单元格的文字用空格连接，位置不变
                if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        addTableRow(lines, number, row);
                    }
                    continue;
                }
                if (!(element instanceof XWPFParagraph paragraph)) {
                    // 目录域、内容控件等元素读不出有序文字，跳过
                    log.debug("跳过不支持的正文排版，段={}", number);
                    continue;
                }
                String text = paragraph.getText().replace('\u3000', ' ').strip();
                if (paragraph.getCTP().getDomNode() instanceof Element xml) {
                    // 文本框里的文字 POI 已经按原顺序并进段落正文；正文为空时才单独去读文本框：
                    // 不读会丢题，两种情况都读又会重复
                    NodeList boxes = xml.getElementsByTagNameNS(WORD_NS, "txbxContent");
                    if (boxes.getLength() > 0 && text.isBlank()) {
                        String lastInner = "";
                        for (int i = 0; i < boxes.getLength(); i++) {
                            for (Node node = boxes.item(i).getFirstChild(); node != null;
                                    node = node.getNextSibling()) {
                                if (node instanceof Element inner && "p".equals(inner.getLocalName())) {
                                    String innerText = textOf(inner);
                                    if (!innerText.isBlank() && !innerText.equals(lastInner)) {
                                        lines.add(new Line(number, innerText));
                                        lastInner = innerText;
                                    }
                                }
                            }
                        }
                        continue;
                    }
                    // 图片里的文字读不出来：跳过图片，段落上原有的文字照常保留
                    if (xml.getElementsByTagNameNS(WORD_NS, "drawing").getLength() > 0
                            || xml.getElementsByTagNameNS(WORD_NS, "pict").getLength() > 0) {
                        if (!text.isBlank()) {
                            addLine(lines, underlined, number, paragraph, text);
                        }
                        continue;
                    }
                }
                // Word 自动编号的题号不在正文里，无法按文本切题；沿样式继承链向上查
                var numId = paragraph.getNumID();
                String styleId = paragraph.getStyleID();
                Set<String> visited = new HashSet<>();
                while (numId == null && styleId != null && document.getStyles() != null
                        && visited.add(styleId)) {
                    XWPFStyle style = document.getStyles().getStyle(styleId);
                    if (style == null) {
                        break;
                    }
                    var properties = style.getCTStyle().getPPr();
                    if (properties != null && properties.isSetNumPr()
                            && properties.getNumPr().isSetNumId()) {
                        numId = properties.getNumPr().getNumId().getVal();
                    }
                    styleId = style.getBasisStyleID();
                }
                if (numId != null && numId.signum() != 0 && document.getNumbering() != null) {
                    BigInteger rawLevel = paragraph.getNumIlvl();
                    int level = rawLevel == null ? 0 : rawLevel.intValue();
                    String prefix = autoNumberPrefix(document.getNumbering(), numId, level, numberCounters);
                    if (!text.isBlank() && prefix != null && !prefix.isEmpty()) {
                        text = prefix + " " + text;
                    }
                }
                addLine(lines, underlined, number, paragraph, text);

            }
        } catch (IOException | RuntimeException ex) {
            log.warn("读取 DOCX 正文失败", ex);
            throw new BaseException(CodeEnum.PARSE_FAILED, "无法读取 DOCX 内容，请检查文件后重新上传");
        }
        return lines;
    }

    /**
     * 看章节标题里的题型词，判断这个章节与本次上传题型的关系。
     * <p>「一、单项选择题」属于本次题型，「二、填空题」属于其他题型；
     * 两种词都有或都没有时判断不了，返回 UNKNOWN，交给题目内容去判断。
     */
    private Region sectionKind(String text) {
        Matcher matcher = SECTION.matcher(text);
        if (!matcher.find()) {
            return Region.UNKNOWN;
        }
        String title = text.substring(matcher.end());
        boolean choice = containsAny(title, CHOICE_WORDS);
        boolean other = containsAny(title, OTHER_WORDS);
        if (choice == other) {
            return Region.UNKNOWN;
        }
        return choice ? Region.TARGET : Region.OTHER;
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

    /** 把表格的一行读成一段文字：各单元格用空格连接，横向合并造成的重复单元格只取一次。 */
    private static void addTableRow(List<Line> lines, int number, XWPFTableRow row) {
        StringBuilder text = new StringBuilder();
        String last = "";
        for (XWPFTableCell cell : row.getTableCells()) {
            String part = cell.getText().replace('\u3000', ' ').replace('\n', ' ')
                    .replaceAll("\\s+", " ").strip();
            if (part.isEmpty() || part.equals(last)) {
                continue;
            }
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(part);
            last = part;
        }
        if (text.length() > 0) {
            lines.add(new Line(number, text.toString()));
        }
    }

    /** 记下带下划线的段（留给后面判定填空题），再加入正文行。 */
    private static void addLine(List<Line> lines, BitSet underlined, int number,
                                XWPFParagraph paragraph, String text) {
        for (XWPFRun run : paragraph.getRuns()) {
            var underline = run.getUnderline();
            if (underline != null && underline != UnderlinePatterns.NONE) {
                underlined.set(number);
                break;
            }
        }
        lines.add(new Line(number, text));
    }

    /** 取一个段落元素里全部文字节点的内容，用来读文本框里的段落。 */
    private static String textOf(Element paragraph) {
        StringBuilder text = new StringBuilder();
        NodeList texts = paragraph.getElementsByTagNameNS(WORD_NS, "t");
        for (int i = 0; i < texts.getLength(); i++) {
            // 底层 XML 库没有实现 getTextContent()，要自己把文字节点拼起来
            for (Node child = texts.item(i).getFirstChild(); child != null; child = child.getNextSibling()) {
                short type = child.getNodeType();
                if (type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE) {
                    text.append(child.getNodeValue());
                }
            }
        }
        return text.toString().replace('\u3000', ' ').strip();
    }

    /**
     * 按 Word 的编号设置，算出一个自动编号段落在页面上显示的编号，例如「1.」「（1）」「一、」。
     * <p>每个编号列表单独计数，起始值取文件里的设置；只还原最外层的编号。
     * 项目符号返回空串；还原不了的格式返回 null，这一段就按普通正文处理。
     */
    private String autoNumberPrefix(XWPFNumbering numbering, BigInteger numId, int level,
                                    Map<BigInteger, Long> counters) {
        if (level != 0) {
            return null;
        }
        XWPFNum num = numbering.getNum(numId);
        if (num == null || num.getCTNum().getAbstractNumId() == null) {
            return null;
        }
        long start = 1;
        boolean startOverridden = false;
        for (CTNumLvl override : num.getCTNum().getLvlOverrideList()) {
            if (override.getIlvl().intValue() == 0 && override.isSetStartOverride()) {
                start = override.getStartOverride().getVal().longValue();
                startOverridden = true;
            }
        }
        String format = "decimal";
        String text = "%1.";
        XWPFAbstractNum abstractNum = numbering.getAbstractNum(num.getCTNum().getAbstractNumId().getVal());
        if (abstractNum != null) {
            for (CTLvl definition : abstractNum.getCTAbstractNum().getLvlList()) {
                if (definition.getIlvl().intValue() != 0) {
                    continue;
                }
                if (definition.getNumFmt() != null) {
                    format = definition.getNumFmt().getVal().toString();
                }
                if (definition.getLvlText() != null) {
                    text = definition.getLvlText().getVal();
                }
                if (!startOverridden && definition.getStart() != null) {
                    start = definition.getStart().getVal().longValue();
                }
            }
        }
        // 空段落也占一个编号，这样后面算出的编号才和页面上显示的一致
        long current = counters.merge(numId, start, (previous, unused) -> previous + 1);
        if ("bullet".equals(format) || "none".equals(format)) {
            return "";
        }
        String digits;
        switch (format) {
            case "decimal", "decimalZero", "decimalFullWidth", "decimalHalfWidth" -> digits = String.valueOf(current);
            case "chineseCounting", "chineseCountingThousand", "japaneseCounting" -> digits = chineseNumber(current);
            case "upperLetter" -> digits = current >= 1 && current <= 26 ? String.valueOf((char) ('A' + current - 1)) : null;
            default -> {
                return null;
            }
        }
        if (digits == null || text == null || text.contains("%2")) {
            return null;
        }
        return text.replace("%1", digits).strip();
    }

    /** 把 1～99 转成中文数字，超出范围返回 null。 */
    private static String chineseNumber(long value) {
        String[] digits = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
        if (value >= 1 && value <= 9) {
            return digits[(int) value];
        }
        if (value == 10) {
            return "十";
        }
        if (value >= 11 && value <= 19) {
            return "十" + digits[(int) (value % 10)];
        }
        if (value >= 20 && value <= 99) {
            return digits[(int) (value / 10)] + "十" + (value % 10 == 0 ? "" : digits[(int) (value % 10)]);
        }
        return null;
    }

    /**
     * 按固定顺序分类，命中即停：空 → 页码 → 区块标题 → 题号 → 选项 → 答案 → 正文。
     * <p>区块标题必须排在题号前，否则「一、」开头的题干会被误判；
     * 但它又要求下一段确实是题号，否则「一、二级目录」会被当成标题吞掉。
     */
    private Kind classify(String text, Line next) {
        if (text.isBlank()) return Kind.BLANK;
        if (PAGE.matcher(text).matches()) return Kind.PAGE;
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

    /** 从段首选项向后找下一个期望字母，去掉选项尾部排版符号。 */
    private void scanOptions(Line line, Draft draft) {
        String text = line.text();
        Matcher mark = MARK.matcher(text);
        mark.lookingAt();
        char key = mark.group(1).charAt(0);
        char expected = (char) ('A' + draft.options.size());
        if (expected > 'F') {
            draft.errors.add(line.number(), "选择题最多六个选项（A～F）");
            return;
        }
        if (key != expected) {
            draft.errors.add(line.number(), "选项应为「" + expected + "」，实际是「" + key
                    + "」；选项必须从 A 起连续排列");
            return;
        }
        // 括号答案里的字母不算选项标记，先把这些区间算出来
        List<int[]> inline = inlineRanges(text);
        int start = mark.end();
        while (true) {
            int end = text.length();
            int nextStart = -1;
            if (key < 'F') {
                for (boolean found = mark.find(start); found; found = mark.find()) {
                    if (mark.group(1).charAt(0) == key + 1 && !insideAny(inline, mark.start())) {
                        end = mark.start();
                        nextStart = mark.end();
                        break;
                    }
                }
            } else if (EXTRA_MARK.matcher(text.substring(start)).find()) {
                // F 之后还出现 G～Z 标记，说明选项超过六个
                draft.errors.add(line.number(), "选择题最多六个选项（A～F）");
                return;
            }
            // 清掉选项末尾的排版填充符，例如「短作业优先···」
            String value = FILLER.matcher(text.substring(start, end)).replaceFirst("").strip();
            draft.options.add(new OptionVO(String.valueOf(key), value));
            if (nextStart < 0) {
                return;
            }
            key++;
            start = nextStart;
        }
    }

    /**
     * 找「题干 | 选项」的分界：必须同时看到 A 和 B 两个标记，才认定这段含选项。
     * <p>这样「见附录 B. 说明」「参见附录 A. 表格」这类正文不会被误切开，整段仍是题干。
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
                    // 第一个非括号标记不是 A，整段当题干
                    return -1;
                }
                aStart = mark.start();
            } else if (key == 'B') {
                // A、B 都在，才认定是同段选项
                return aStart;
            }
        }
        return -1;
    }

    /** 记录括号答案的字符区间，例如（B）或(AC)。 */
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

    /** 判断某个下标是否落在任一区间内，用来跳过括号答案里的字母。 */
    private boolean insideAny(List<int[]> ranges, int index) {
        for (int[] range : ranges) {
            if (index >= range[0] && index < range[1]) {
                return true;
            }
        }
        return false;
    }

    /** 优先提取括号答案，遮掉题面答案并校验选项范围。 */
    private String collectAnswer(Draft draft) {
        Matcher inline = INLINE.matcher(draft.stem);
        String answer = draft.rawAnswer;
        int line = draft.answerLine;
        if (inline.find()) {
            answer = inline.group(1);
            line = draft.firstLine;
            // 括号在题干末尾时直接删掉，不留占位；在中间才补 ______
            boolean atEnd = draft.stem.substring(inline.end()).isBlank();
            draft.stem = inline.replaceFirst(atEnd ? "" : "______").strip();
        }
        // 没写答案也合法，返回 null 表示「待补答案」，不报错
        if (answer == null || answer.isBlank()) {
            return null;
        }
        if (!ANSWER.matcher(answer).matches()) {
            draft.errors.add(line, "答案格式不正确，请使用 B、AC 或 A,C 等格式");
            return null;
        }
        String compact = answer.replaceAll("[\\s,，、]", "");
        char last = (char) ('A' + draft.options.size() - 1);
        for (int i = 0; i < compact.length(); i++) {
            if (compact.charAt(i) > last) {
                draft.errors.add(line, "答案字母超出本题选项范围 A～" + last);
                return null;
            }
        }
        return compact;
    }

    /**
     * 按块内内容判题型，不参考章节标题：
     * 2 个及以上选项 → 选择题（上限由选项标记的校验保证）；没写选项但有下划线或空括号 → 填空题；
     * 其余 → 其他题型。
     */
    private BlockType blockType(Draft draft) {
        if (draft.options.size() >= 2) {
            return BlockType.CHOICE;
        }
        if (!draft.hasOptionMarker && (draft.underlined || BLANK_SLOT.matcher(draft.stem).find())) {
            return BlockType.FILL;
        }
        return BlockType.OTHER;
    }

    /**
     * 过滤非目标题，校验选择题并生成候选 DTO。
     *
     * <p>题型不符的题目整块跳过，里面的格式问题一并忽略；只有属于本次上传题型的题目
     * 出错时才把错误上报。
     *
     * @return true 表示这一块属于非目标题型，已被跳过
     */
    private boolean finish(Draft draft, ParseErrors errors, List<QuestionCandidateDTO> result,
                           Region region) {
        if (draft == null) {
            return false;
        }
        // 1. 判题型。不是选择题、也没写过选项标记的块属于本次范围之外，直接丢弃
        BlockType type = blockType(draft);
        if (type != BlockType.CHOICE && !draft.hasOptionMarker) {
            // 标题写明是选择题的区域里，每道题都应该能组成选择题，找不到选项说明这道题读丢了。
            // 例外是题号在这里重新从 1 开始：说明进入了没有标题的新题型区域，仍按题目内容判断
            if (region == Region.TARGET && !draft.numberRestarted) {
                errors.add(draft.firstLine, "这道题在选择题区域内，但没有找到选项");
            } else {
                log.debug("忽略非目标题型，题号={}，类型={}", draft.number, type);
            }
            return true;
        }
        // 2. 标题写明是其他题型的区域：即使出现选项标记也整块丢弃，不追究里面的格式问题
        if (region == Region.OTHER) {
            log.debug("忽略其他题型区域内的题块，题号={}", draft.number);
            return true;
        }
        // 写过选项标记却组不成选择题，说明排版写错了，必须报错，不能当填空题丢掉
        if (type != BlockType.CHOICE && draft.errors.total == 0) {
            draft.errors.add(draft.firstLine, "选择题必须有 2～6 个从 A 起连续排列的选项");
        }
        if (draft.stem.isBlank()) {
            draft.errors.add(draft.firstLine, "题干不能为空");
        }
        // 2. 只对选择题提取答案；填空、简答没有选项字母可校验
        String answer = null;
        if (type == BlockType.CHOICE) {
            answer = collectAnswer(draft);
        }
        if (draft.errors.total > 0) {
            errors.merge(draft.errors);
            return false;
        }
        // 3. 校验通过，生成候选题；答案保持原文形式，入库前再转成 A,C
        result.add(QuestionCandidateDTO.builder().firstLine(draft.firstLine).stem(draft.stem)
                .options(List.copyOf(draft.options)).rawAnswer(answer).analysis(draft.analysis).build());
        return false;
    }

    /** 一道题的草稿：从题号开始收集，收题时一次性校验。 */
    private static final class Draft {
        private final int number;                                  // 题号
        private final int firstLine;                               // 起始段号，报错时指位置
        private final boolean numberRestarted;                     // 题号是否在这里重新从 1 开始
        private final List<OptionVO> options = new ArrayList<>(4); // 选项，按原文顺序
        private final ParseErrors errors = new ParseErrors();      // 本题自己的错误
        private Phase phase = Phase.STEM;                          // 当前阶段
        private String stem = "";                                  // 题干，可跨段
        private String rawAnswer;                                  // 答案原文，未归一化
        private String analysis;                                   // 解析，可为空
        private int answerLine;                                    // 答案所在段号
        private boolean underlined;                                // 题干里是否有下划线
        private boolean hasOptionMarker;                           // 是否出现过选项标记

        /** 以题号段落作为候选题起点。 */
        private Draft(int number, int firstLine, boolean numberRestarted) {
            this.number = number;
            this.firstLine = firstLine;
            this.numberRestarted = numberRestarted;
        }

        /** 把被换行拆开的选项后半句接到上一个选项末尾，只在英文或数字相邻时补一个空格。 */
        private void appendToLastOption(String text) {
            if (text.isEmpty() || options.isEmpty()) {
                return;
            }
            OptionVO last = options.get(options.size() - 1);
            String current = last.getText() == null ? "" : last.getText();
            boolean space = !current.isEmpty() && (isAsciiWord(current.codePointBefore(current.length()))
                    || isAsciiWord(text.codePointAt(0)));
            last.setText(current + (space ? " " : "") + text);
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