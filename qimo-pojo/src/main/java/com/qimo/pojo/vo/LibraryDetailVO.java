package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 题库详情与预览出参（《04-接口设计》5.1）。
 * <p>total 同时承担「共 N 题」与分页总数两个角色。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LibraryDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    private Long id;

    /** 题库名称 */
    private String title;

    /** 题目总数 */
    private Integer total;

    /** 有标准答案的题数 */
    private Integer withAnswer;

    /** 待补答案的题数 */
    private Integer withoutAnswer;

    /** 当前页码 */
    private Integer page;

    /** 每页题数 */
    private Integer size;

    /** 当前页题目 */
    private List<QuestionVO> questions;
}
