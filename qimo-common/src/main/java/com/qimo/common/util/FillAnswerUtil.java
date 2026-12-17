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

    /**
     * 用户作答归一化并校验。
     * <p>userAnswer 是「空1|空2」：必须恰好 blankCount 段，每段 strip 后非空，整串 ≤256 字符。
     *
     * @return 规范化的「空1|空2」；不合法返回 null（调用方抛 A0404）
     */
    public static String normalizeUserAnswer(String rawAnswer, int blankCount) {
        if (rawAnswer == null || blankCount <= 0) {
            return null;
        }
        String[] parts = rawAnswer.split("\\|", -1);
        if (parts.length != blankCount) {
            return null;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].strip();
            if (part.isEmpty()) {
                return null;
            }
            if (i > 0) {
                result.append('|');
            }
            result.append(part);
        }
        String canonical = result.toString();
        if (canonical.codePointCount(0, canonical.length()) > MAX_ANSWER_LENGTH) {
            return null;
        }
        return canonical;
    }

    /**
     * 修正标准答案用的规范化。
     * <p>与答案行同规则：分隔符为 ;、|、；，允许缺段（缺的补待补空）、允许空段；
     * 但段数不能超过空位数，全空或超长不合法。入库统一用 | 连接、恰好 blankCount 段。
     *
     * @return 规范化的「空1|空2」；不合法返回 null（调用方抛 A0404）
     */
    public static String normalizeStandardAnswer(String rawAnswer, int blankCount) {
        if (rawAnswer == null || rawAnswer.isBlank() || blankCount <= 0) {
            return null;
        }
        String[] parts = rawAnswer.split("[;|；]", -1);
        if (parts.length > blankCount) {
            return null;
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
            return null;
        }
        String canonical = joined.toString();
        return canonical.codePointCount(0, canonical.length()) <= MAX_ANSWER_LENGTH
                ? canonical : null;
    }

    /**
     * 填空题判分：只比较标准答案非空的空位；全部相等才返回 true。
     * <p>两边都是规范形态「空1|空2」，空段表示该空待补（不参与比较）。
     */
    public static boolean judge(String userAnswer, String standardAnswer) {
        if (userAnswer == null || standardAnswer == null) {
            return false;
        }
        String[] userParts = userAnswer.split("\\|", -1);
        String[] standardParts = standardAnswer.split("\\|", -1);
        if (userParts.length != standardParts.length) {
            return false;
        }
        boolean compared = false;
        for (int i = 0; i < standardParts.length; i++) {
            String standard = standardParts[i].strip();
            if (standard.isEmpty()) {
                continue;
            }
            compared = true;
            if (!userParts[i].strip().equals(standard)) {
                return false;
            }
        }
        return compared;
    }
}
