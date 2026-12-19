package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 管理端每日新增用户趋势。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserTrendVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 实际统计天数：7 或 30 */
    private Integer days;

    /** 按日期升序，固定 days 条，最后一条是今天 */
    private List<AdminUserTrendItemVO> trend;
}
