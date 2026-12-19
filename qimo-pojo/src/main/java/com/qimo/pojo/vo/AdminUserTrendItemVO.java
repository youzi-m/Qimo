package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 管理端每日新增用户趋势中的一天。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserTrendItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日期，yyyy-MM-dd */
    private String date;

    /** 当日新增用户数 */
    private Integer total;

    /** 当日新增 Web 账号数 */
    private Integer web;

    /** 当日新增微信账号数 */
    private Integer wechat;
}
