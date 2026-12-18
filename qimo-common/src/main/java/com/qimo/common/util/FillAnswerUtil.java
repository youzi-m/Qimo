package com.qimo.common.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 填空题作答归一化与判分。 */
public final class FillAnswerUtil {

    /** 与 FillParser 的规则、答案列的 varchar(256) 对齐 */
    public static final int MAX_ANSWER_LENGTH = 256;

    /** 规范化题干里的空位：连续下划线，或空括号（内联答案已被 FillParser 抹成空括号） */
    private static final Pattern BLANK = Pattern.compile("_{2,}|[（(][\\s　]*[）)]");

    private FillAnswerUtil() {
    }

    /** 数题干里的空位数；只接收 FillParser 入库后的规范化题干。 */
    public static int countBlanks(String stem) {
        if (stem == null) {
            return 0;
        }
        Matcher matcher = BLANK.matcher(stem);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    /** 校验结果：合法时 value 为规范串、error 为 null；不合法时 value 为 null、error 为给用户看的原因。 */
    private record Check(String value, String error) {
        private static Check ok(String value) {
            return new Check(value, null);
        }

        private static Check fail(String error) {
            return new Check(null, error);
        }
    }

    /**
     * 用户作答归一化并校验。
     * <p>userAnswer 是「空1|空2」：必须恰好 blankCount 段，每段 strip 后非空，整串 ≤256 字符。
     * 存储保留用户原样输入（只去每段首尾空白），全角 / 半角的归一只在判分时做。
     *
     * @return 规范化的「空1|空2」；不合法返回 null（调用方用 {@link #userAnswerError} 取原因，抛 A0404）
     */
    public static String normalizeUserAnswer(String rawAnswer, int blankCount) {
        return checkUserAnswer(rawAnswer, blankCount).value();
    }

    /** 用户作答不合法的原因；合法返回 null。 */
    public static String userAnswerError(String rawAnswer, int blankCount) {
        return checkUserAnswer(rawAnswer, blankCount).error();
    }

    private static Check checkUserAnswer(String rawAnswer, int blankCount) {
        if (blankCount <= 0) {
            return Check.fail("这道题的题干里没有空位，无法作答");
        }
        if (rawAnswer == null || rawAnswer.isBlank()) {
            return Check.fail("答案不能为空");
        }
        String[] parts = rawAnswer.split("\\|", -1);
        if (parts.length != blankCount) {
            return Check.fail("本题有 " + blankCount + " 个空，提交的答案是 " + parts.length + " 段");
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].strip();
            if (part.isEmpty()) {
                return Check.fail("第 " + (i + 1) + " 空还没有填写");
            }
            if (i > 0) {
                result.append('|');
            }
            result.append(part);
        }
        String canonical = result.toString();
        if (canonical.codePointCount(0, canonical.length()) > MAX_ANSWER_LENGTH) {
            return Check.fail("答案总长不能超过 " + MAX_ANSWER_LENGTH + " 个字符");
        }
        return Check.ok(canonical);
    }

    /**
     * 修正标准答案用的规范化。
     * <p>与答案行同规则：分隔符为 ;、|、；，允许缺段（缺的补待补空）、允许空段；
     * 但段数不能超过空位数，全空或超长不合法。入库统一用 | 连接、恰好 blankCount 段。
     *
     * @return 规范化的「空1|空2」；不合法返回 null（调用方用 {@link #standardAnswerError} 取原因，抛 A0404）
     */
    public static String normalizeStandardAnswer(String rawAnswer, int blankCount) {
        return checkStandardAnswer(rawAnswer, blankCount).value();
    }

    /** 修正答案不合法的原因；合法返回 null。 */
    public static String standardAnswerError(String rawAnswer, int blankCount) {
        return checkStandardAnswer(rawAnswer, blankCount).error();
    }

    private static Check checkStandardAnswer(String rawAnswer, int blankCount) {
        if (blankCount <= 0) {
            return Check.fail("这道题的题干里没有空位，无法设置答案");
        }
        if (rawAnswer == null || rawAnswer.isBlank()) {
            return Check.fail("答案不能为空");
        }
        String[] parts = rawAnswer.split("[;|；]", -1);
        if (parts.length > blankCount) {
            return Check.fail("本题只有 " + blankCount + " 个空，答案却有 " + parts.length + " 段");
        }
        StringBuilder joined = new StringBuilder();
        boolean hasAny = false;
        for (int i = 0; i < blankCount; i++) {
            String value = i < parts.length ? parts[i].strip() : "";
            if (i > 0) {
                joined.append('|');
            }
            joined.append(value);
            if (!value.isEmpty()) {
                hasAny = true;
            }
        }
        if (!hasAny) {
            return Check.fail("至少要填写一个空的答案");
        }
        String canonical = joined.toString();
        if (canonical.codePointCount(0, canonical.length()) > MAX_ANSWER_LENGTH) {
            return Check.fail("答案总长不能超过 " + MAX_ANSWER_LENGTH + " 个字符");
        }
        return Check.ok(canonical);
    }

    /**
     * 填空题标准答案是否完整：非 null 且每个空段都有答案。
     * <p>只要有一个空段为空（如「12|」或「|上海」），整题按待补处理，不参与判分。
     */
    public static boolean isComplete(String standardAnswer) {
        if (standardAnswer == null || standardAnswer.isEmpty()) {
            return false;
        }
        for (String part : standardAnswer.split("\\|", -1)) {
            if (part.strip().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 填空题判分：标准答案必须完整，且每个空都相等才返回 true。
     * <p>有空段（待补）的题不判分，调用方先用 {@link #isComplete(String)} 判为待补并让 correct 为 null；
     * 这里对不完整的标准答案一律返回 false 兜底。
     * <p>比较前两边都去首尾空白并做 {@link #toHalfWidth(String)}（全角 ASCII 字符与全角空格转半角），
     * 其余严格比较：区分大小写，内部空格、中文标点（，。、等）不归一。
     */
    public static boolean judge(String userAnswer, String standardAnswer) {
        if (userAnswer == null || !isComplete(standardAnswer)) {
            return false;
        }
        String[] userParts = userAnswer.split("\\|", -1);
        String[] standardParts = standardAnswer.split("\\|", -1);
        if (userParts.length != standardParts.length) {
            return false;
        }
        for (int i = 0; i < standardParts.length; i++) {
            if (!toHalfWidth(userParts[i].strip()).equals(toHalfWidth(standardParts[i].strip()))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 全角转半角，只用于判分比较：全角 ASCII 区 U+FF01～U+FF5E（！～～，含全角字母、数字、括号、逗号、分号等）
     * 映射到 U+0021～U+007E，全角空格 U+3000 映射到半角空格；其他字符（中文、中文句号「。」、顿号「、」等）不变。
     * 手机中文输入法常打出「skew（）」「Ａ」这类全角字符，归一后与标准答案「skew()」「A」判为相同。
     */
    public static String toHalfWidth(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\uFF01' && c <= '\uFF5E') {
                sb.append((char) (c - 0xFEE0));
            } else if (c == '\u3000') {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
