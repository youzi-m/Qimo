package com.qimo.pojo.enums;

import lombok.Getter;

/**
 * 题号面板中每道题的状态，对应 {@code GET /api/quiz/{sessionId}/items} 的 state 字段。
 */
@Getter
public enum QuestionStateEnum {

    /** 答对（绿块） */
    CORRECT("答对"),

    /** 答错（红块） */
    WRONG("答错"),

    /** 没答（白块） */
    UNANSWERED("未作答"),

    /** 答了但题目没答案，不判分（白块 + 浅灰描边） */
    UNJUDGED("未判分");

    private final String desc;

    QuestionStateEnum(String desc) {
        this.desc = desc;
    }
}
