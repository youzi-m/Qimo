package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 刷题页的单道题。
 * <p>未作答时不返回 standardAnswer，防止作答前被看到。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizQuestionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题目 id，作答时使用 */
    private Long id;

    /** 题库内题号 */
    private Integer seq;

    /** 题干 */
    private String stem;

    /** 题型：choice 选择题 / fill 填空题 */
    private String type;

    /** 选项 */
    private List<OptionVO> options;

    /** 是否多选，决定单选或多选交互 */
    private Boolean multiple;

    /** 是否可判分：题目有标准答案时为 true，待补答案题为 false */
    private Boolean judgeable;

    /** 我选过的答案，未答为 null */
    private String myAnswer;

    /** 正确答案，仅已答过才有值 */
    private String standardAnswer;

    /** 是否答对，已答过才有值；未判分为 null */
    private Boolean correct;
}
