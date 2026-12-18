package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 提交作答入参。
 */
@Data
public class SubmitAnswerDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题目 id，必须是本次会话内的题 */
    @NotNull(message = "题目 id 不能为空")
    private Long questionId;

    /** 用户作答：选择题单选 "B"、多选 "A,C"；填空题按空位顺序 "空1|空2"（每段非空、段数=空位数） */
    @NotBlank(message = "答案不能为空")
    private String userAnswer;
}
