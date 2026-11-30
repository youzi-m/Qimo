package com.qimo.pojo.enums;

import lombok.Getter;

/**
 * 出题顺序。接口层用大写字符串（SEQUENTIAL / RANDOM），库中存 tinyint。
 */
@Getter
public enum OrderModeEnum {

    /** 顺序 */
    SEQUENTIAL(0, "顺序"),

    /** 随机 */
    RANDOM(1, "随机");

    private final Integer code;
    private final String desc;

    OrderModeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static OrderModeEnum of(Integer code) {
        for (OrderModeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    public static OrderModeEnum of(String name) {
        for (OrderModeEnum value : values()) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }
}
