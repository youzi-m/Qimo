package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 开始 / 继续 / 重做出参（《04-接口设计》6.2）。
 * <p>当前题目随会话一起返回，免去首屏二次请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizSessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话 id */
    private Long sessionId;

    /** 题库 id */
    private Long libraryId;

    /** 题库名称，页面标题 */
    private String libraryTitle;

    /** 总题数 */
    private Integer total;

    /** 当前题号，首次为 1，续答为第一道未答题 */
    private Integer currentPosition;

    /** 当前出题顺序 */
    private String orderMode;

    /** 是否续答，重做恒为 false */
    private Boolean resumed;

    /** 当前题目 */
    private QuizQuestionVO question;
}
