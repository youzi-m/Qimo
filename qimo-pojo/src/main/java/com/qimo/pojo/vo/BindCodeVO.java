package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 生成绑定码的返回结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BindCodeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 6 位数字绑定码 */
    private String bindCode;

    /** 有效秒数（当前固定为 300） */
    private Integer expireSeconds;
}
