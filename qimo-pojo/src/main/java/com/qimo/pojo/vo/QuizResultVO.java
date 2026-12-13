package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 结果页数据。
 * <p>accuracy = round(correctCount / (total - unjudgedCount) × 100)，分母为 0 时返回 0。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话 id */
    private Long sessionId;

    /** 题库 id，「返回题库」「全部重做」跳转用 */
    private Long libraryId;

    /** 题库名称，页面标题 */
    private String libraryTitle;

    /** 总题数 */
    private Integer total;

    /** 答对题数 */
    private Integer correctCount;

    /** 答错题数，本次会话内 */
    private Integer wrongCount;

    /** 可重做的错题数：本次答错且当前仍在错题库 */
    private Integer redoWrongCount;

    /** 待补答案题数，不计入正确率分母 */
    private Integer unjudgedCount;

    /** 正确率（百分比，四舍五入取整） */
    private Integer accuracy;

    /** 创建日期 yyyy-MM-dd */
    private String createTime;
}
