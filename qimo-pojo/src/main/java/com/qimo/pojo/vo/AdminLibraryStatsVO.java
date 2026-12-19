package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 管理端全站题库统计。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLibraryStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库总数 */
    private Integer total;

    /** 题目总数，取 question 表总行数 */
    private Integer questions;

    /** 选择题题库数 */
    private Integer choice;

    /** 填空题题库数 */
    private Integer fill;
}
