package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 取题结果，用于翻页、跳题与刷新恢复。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizQuestionPageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库名称，刷新后恢复页面标题 */
    private String libraryTitle;

    /** 本次出题顺序，刷新后恢复页面上的顺序标识 */
    private String orderMode;

    /** 总题数，进度条分母 */
    private Integer total;

    /** 题目 */
    private QuizQuestionVO question;
}
