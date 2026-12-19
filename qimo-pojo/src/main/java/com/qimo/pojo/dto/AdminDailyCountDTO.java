package com.qimo.pojo.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 管理端按自然日聚合的新增数量。
 */
@Data
public class AdminDailyCountDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日期 */
    private LocalDate statDate;

    /** 当日新增数量 */
    private Integer dailyCount;
}
