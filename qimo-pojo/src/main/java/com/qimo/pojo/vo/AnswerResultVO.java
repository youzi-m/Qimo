package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 提交作答出参（《04-接口设计》6.3）。
 * <p>答错不是错误：一律 code = "0"，对错看 correct。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否可判分，待补答案的题为 false */
    private Boolean judgeable;

    /** 是否答对，judgeable = false 时为 null */
    private Boolean correct;

    /** 你选的答案（已归一化） */
    private String userAnswer;

    /** 正确答案，judgeable = false 时为 null */
    private String standardAnswer;
}
