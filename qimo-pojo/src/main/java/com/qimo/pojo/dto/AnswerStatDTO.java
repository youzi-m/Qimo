package com.qimo.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 8.2 单库答题记录聚合结果。
 * <p>只用于 Service 内部承接 SQL 结果，不出接口。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerStatDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 全部作答次数（含未判分记录） */
    private Integer totalAnswers;

    /** 答对次数 */
    private Integer correctCount;

    /** 答错次数 */
    private Integer wrongCount;
}
