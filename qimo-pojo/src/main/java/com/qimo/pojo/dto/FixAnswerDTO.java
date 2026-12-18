package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 修正标准答案入参。
 */
@Data
public class FixAnswerDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 修正后的标准答案：选择题单选 "C"、多选 "A,C"（大小写、顺序、全角半角不限）；
     * 填空题按空位顺序 "空1|空2"，也可用 ; / ； 分隔，缺段会补待补空（允许只填部分空），存储统一为 |。
     */
    @NotBlank(message = "答案不能为空")
    private String newAnswer;
}
