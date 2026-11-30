package com.qimo.util;

import com.qimo.pojo.enums.QuestionTypeEnum;

/**
 * 判分工具类（BR-SCORE-*）。
 * <p>纯静态方法：不依赖 Spring、不查库、不打日志、不抛业务异常。
 * <p>调用方只有三处：作答当场判分、答案修正后重算、导入时归一化答案。
 * <p>放在 server 而非 common：它认识题型，属于业务规则（《02-架构设计》2.2）。
 */
public final class ScoreUtil {

    private ScoreUtil() {
    }

    /**
     * 判分。
     * <p>标准答案归一化后为空 → judgeable = false（待补答案，不抛异常）；
     * 用户答案归一化后为空 → 判错；归一化后完全相等即判对，不设半对。
     *
     * @param type     题型，非选择题属编码错误
     * @param standard 标准答案，可为 null
     * @param user     用户作答，可为 null
     * @return 判分结果
     */
    public static JudgeResult judge(QuestionTypeEnum type, String standard, String user) {
        // TODO BR-SCORE-01~06
        throw new UnsupportedOperationException("ScoreUtil.judge 待实现");
    }

    /**
     * 答案归一化，七步：null 转空串 → 去空白 → 全角转半角 → 转大写 → 拆分 → 只留 A–Z → 去重升序拼回。
     *
     * @param type 题型
     * @param raw  原始答案，可为 null
     * @return 单选 "A"、多选 "A,C"，空输入得 ""
     */
    public static String normalize(QuestionTypeEnum type, String raw) {
        // TODO BR-SCORE-06
        throw new UnsupportedOperationException("ScoreUtil.normalize 待实现");
    }

    /**
     * 判分结果。
     *
     * @param judgeable      是否可判分（待补答案的题为 false）
     * @param correct        是否答对
     * @param standardAnswer 归一化后的标准答案
     */
    public record JudgeResult(boolean judgeable, boolean correct, String standardAnswer) {
    }
}
