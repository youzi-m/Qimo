package com.qimo.pojo.enums;

import lombok.Getter;

/**
 * 刷题会话状态。
 */
@Getter
public enum SessionStatusEnum {

    /** 进行中 */
    ONGOING(0, "进行中"),

    /** 已结束 */
    FINISHED(1, "已结束");

    private final Integer code;
    private final String desc;

    SessionStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SessionStatusEnum of(Integer code) {
        for (SessionStatusEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
