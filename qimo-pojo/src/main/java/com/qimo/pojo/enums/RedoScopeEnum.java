package com.qimo.pojo.enums;

import lombok.Getter;

/**
 * 重做范围，对应 {@code POST /api/quiz} 的 scope 参数。
 * <p>不传表示开始或继续；传值则强制新建会话。
 */
@Getter
public enum RedoScopeEnum {

    /** 全部重做 */
    ALL("全部重做"),

    /** 只做错题 */
    WRONG("只做错题");

    private final String desc;

    RedoScopeEnum(String desc) {
        this.desc = desc;
    }

    public static RedoScopeEnum of(String name) {
        for (RedoScopeEnum value : values()) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }
}
