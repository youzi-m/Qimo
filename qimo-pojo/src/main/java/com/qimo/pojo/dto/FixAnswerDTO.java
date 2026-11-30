package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 修正标准答案入参（《04-接口设计》5.5）。
 */
@Data
public class FixAnswerDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 修正后的答案，单选 "C"，多选 "A,C"；大小写、顺序、全角半角不限 */
    @NotBlank(message = "答案不能为空")
    private String newAnswer;
}
