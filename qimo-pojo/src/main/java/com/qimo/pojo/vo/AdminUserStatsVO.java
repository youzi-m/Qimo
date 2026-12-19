package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 管理端全站用户统计。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户总数 */
    private Integer total;

    /** Web 端用户数 */
    private Integer web;

    /** 小程序端用户数 */
    private Integer wechat;

    /** 双端绑定用户数 */
    private Integer bound;
}
