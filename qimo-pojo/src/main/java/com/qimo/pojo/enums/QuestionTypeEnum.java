package com.qimo.pojo.enums;

import lombok.Getter;

/**
 * 题型。库中存 tinyint。
 * <p>V1 只做选择题（单选与多选同一套规则，仅由答案格式体现）。
 */
@Getter
public enum QuestionTypeEnum {

    /** 选择题 */
    CHOICE(1, "选择题"),

    /** 填空题（V1.5） */
    BLANK(2, "填空题");

    private final Integer code;
    private final String desc;

    QuestionTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static QuestionTypeEnum of(Integer code) {
        for (QuestionTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
