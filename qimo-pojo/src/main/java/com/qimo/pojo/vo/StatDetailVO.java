package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 单库统计详情出参（《04-接口设计》8.2）。
 * <p>统计按「次」计（答题记录条数），与错题本按「道」计刻意不同（BR-WRONG-06）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    private Long libraryId;

    /** 题库名称 */
    private String libraryTitle;

    /** 累计作答次数（含重复作答） */
    private Integer totalAnswers;

    /** 答对次数 */
    private Integer correctCount;

    /** 答错次数 */
    private Integer wrongCount;

    /** 正确率（百分比，四舍五入取整） */
    private Integer accuracy;

    /** 错题次数排行，按次数降序，最多 10 条 */
    private List<TopWrongVO> topWrong;
}
