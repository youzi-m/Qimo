package com.qimo.pojo.enums;

import lombok.Getter;

/**
 * 导入任务状态（《00-需求规格》6.5 状态机）。
 * <p>状态只能单向流转：PENDING → RUNNING → SUCCESS / FAILED，进入终态不可变更。
 */
@Getter
public enum TaskStatusEnum {

    /** 待处理 */
    PENDING(0, "待处理"),

    /** 进行中 */
    RUNNING(1, "进行中"),

    /** 成功 */
    SUCCESS(2, "成功"),

    /** 失败（可重试） */
    FAILED(3, "失败");

    private final Integer code;
    private final String desc;

    TaskStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static TaskStatusEnum of(Integer code) {
        for (TaskStatusEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 是否终态（终态不再变化） */
    public boolean isFinal() {
        return this == SUCCESS || this == FAILED;
    }
}
