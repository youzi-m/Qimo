package com.qimo.common.util;

import java.util.Locale;
import java.util.TreeSet;

/** 答案归一化与判分。 */
public final class AnswerUtil {

    private AnswerUtil() {
    }

    /**
     * 归一化为入库约定形态：去分隔符、转大写、去重、升序、逗号拼接。
     * <p>例如 " a，c " 得到 "A,C"；空输入返回 null。
     * <p>同一答案只能有一种入库形态，否则判分时字符串比较会误判。
     */
    public static String normalize(String rawAnswer) {
        if (rawAnswer == null || rawAnswer.isBlank()) {
            return null;
        }
        TreeSet<Character> letters = new TreeSet<>();
        for (char letter : rawAnswer.toUpperCase(Locale.ROOT).toCharArray()) {
            if (letter >= 'A' && letter <= 'Z') {
                letters.add(letter);
            }
        }
        if (letters.isEmpty()) {
            return null;
        }
        StringBuilder answer = new StringBuilder();
        for (char letter : letters) {
            if (answer.length() > 0) {
                answer.append(',');
            }
            answer.append(letter);
        }
        return answer.toString();
    }

    /**
     * 判分：用户作答与标准答案归一化后完全相等即为正确。
     * <p>两边都要归一化，因为历史数据里的 user_answer 可能未归一化。
     *
     * @param userAnswer    用户作答
     * @param correctAnswer 标准答案，调用方应已归一化
     * @return 相等返回 true；用户作答为空返回 false
     */
    public static boolean judge(String userAnswer, String correctAnswer) {
        String normalized = normalize(userAnswer);
        return normalized != null && normalized.equals(correctAnswer);
    }
}
