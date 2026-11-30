package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 结果页出参（《04-接口设计》6.6）。
 * <p>accuracy = round(correctCount / total × 100)，未作答按 0 分计。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话 id */
    private Long sessionId;

    /** 总题数 */
    private Integer total;

    /** 答对题数 */
    private Integer correctCount;

    /** 答错题数（本次会话内） */
    private Integer wrongCount;

    /** 该题库错题本中的题目总数 */
    private Integer wrongBookCount;

    /** 正确率（百分比，四舍五入取整） */
    private Integer accuracy;

    /** 创建日期 yyyy-MM-dd */
    private String createTime;
}
