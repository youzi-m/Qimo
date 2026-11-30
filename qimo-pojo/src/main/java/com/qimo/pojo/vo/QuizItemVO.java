package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 题号面板中的一个格子（《04-接口设计》6.5）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话内位置 */
    private Integer position;

    /** CORRECT / WRONG / UNANSWERED / UNJUDGED */
    private String state;

    /** 是否多选，true 时格子右上角加一个绿点 */
    private Boolean multiple;
}
