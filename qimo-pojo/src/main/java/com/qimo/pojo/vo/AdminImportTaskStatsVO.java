package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 管理端全站上传任务状态统计。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminImportTaskStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 任务总数 */
    private Integer total;

    /** 成功任务数，status = 2 */
    private Integer success;

    /** 失败任务数，status = 3 */
    private Integer failed;

    /** 进行中任务数，包含待处理(0)和进行中(1) */
    private Integer running;
}
