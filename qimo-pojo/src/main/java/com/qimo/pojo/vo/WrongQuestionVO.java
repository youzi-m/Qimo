package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 错题本右侧的单道错题（《04-接口设计》7.4）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WrongQuestionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题目 id，移出错题本时使用 */
    private Long questionId;

    /** 题库内原始题号 */
    private Integer seq;

    /** 题干 */
    private String stem;

    /** 最后一次错误答案（归一化后的值） */
    private String lastWrongAnswer;

    /** 正确答案，待补答案的题为 null */
    private String correctAnswer;
}
