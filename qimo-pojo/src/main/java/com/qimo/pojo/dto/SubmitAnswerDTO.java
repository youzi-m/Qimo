package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 提交作答入参（《04-接口设计》6.3）。
 */
@Data
public class SubmitAnswerDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题目 id，必须是本次会话内的题 */
    @NotNull(message = "题目 id 不能为空")
    private Long questionId;

    /** 用户所选答案，单选 "B"，多选 "A,C" */
    @NotBlank(message = "答案不能为空")
    private String userAnswer;
}
