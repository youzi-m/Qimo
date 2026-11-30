package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 开始 / 继续 / 重做入参（《04-接口设计》6.2）。
 */
@Data
public class QuizStartDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    @NotNull(message = "题库 id 不能为空")
    private Long libraryId;

    /** 出题顺序：SEQUENTIAL / RANDOM；续答时以已有会话为准 */
    private String orderMode;

    /** 重做范围：ALL / WRONG；不传表示开始或继续 */
    private String scope;
}
