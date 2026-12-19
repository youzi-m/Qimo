package com.qimo.service.admin;

import com.qimo.pojo.vo.AdminImportTaskStatsVO;
import com.qimo.pojo.vo.AdminLibraryStatsVO;
import com.qimo.pojo.vo.AdminUserStatsVO;
import com.qimo.pojo.vo.AdminUserTrendVO;

/**
 * 管理端统计业务。
 */
public interface AdminStatsService {

    /**
     * 查询全站用户聚合统计。
     */
    AdminUserStatsVO getUserStats();

    /**
     * 查询每日新增用户趋势。
     *
     * @param days 统计天数，只接受 7 或 30，其他值按 7 处理
     */
    AdminUserTrendVO getUserTrend(Integer days);

    /**
     * 查询全站题库统计。
     */
    AdminLibraryStatsVO getLibraryStats();

    /**
     * 查询全站上传任务状态统计。
     */
    AdminImportTaskStatsVO getImportTaskStats();
}
