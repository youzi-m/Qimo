package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 选项（题干 options 字段的元素）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OptionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 选项字母 A/B/C/D */
    private String key;

    /** 选项内容 */
    private String text;
}
