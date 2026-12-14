package com.qimo.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 错题本左侧卡片。
 * <p>wrongCount 按题去重：同一道题错多次仍算一道。
 * <p>lastWrongTime 取该题库当前错题的最近答错时间，与列表排序、日期筛选同口径。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WrongLibraryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    private Long libraryId;

    /** 题库名称 */
    private String title;

    /** 题库题型 */
    private String questionType;

    /** 最近一次答错时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastWrongTime;

    /** 题库总题数 */
    private Integer questionCount;

    /** 该题库错题数（按题去重） */
    private Integer wrongCount;
}
