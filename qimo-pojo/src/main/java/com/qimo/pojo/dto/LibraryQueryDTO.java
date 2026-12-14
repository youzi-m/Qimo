package com.qimo.pojo.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDate;

/** 题库列表与错题库列表共用的查询参数。 */
@Builder
@Data
public class LibraryQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    // 用户 ID
    private Long userId;

    // 分页查询参数
    private Integer page;
    // 每页条数
    private Integer size;

    // 题库名称，模糊匹配
    private String title;

    // 题库类型，模糊匹配
    private String questionType;

    // 开始日期，包含当天；5.3 按题库创建时间，7.1 按最近答错时间
    private LocalDate startDate;

    // 结束日期，包含当天；5.3 按题库创建时间，7.1 按最近答错时间
    private LocalDate endDate;

}
