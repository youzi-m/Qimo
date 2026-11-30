package com.qimo.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统计页左侧题库条目（《04-接口设计》8.1）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatLibraryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    private Long libraryId;

    /** 题库名称 */
    private String title;

    /** 总题数 */
    private Integer questionCount;

    /** 最近一次作答时间，从未刷过为 null */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastPracticeTime;
}
