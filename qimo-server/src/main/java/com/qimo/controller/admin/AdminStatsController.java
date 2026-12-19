package com.qimo.controller.admin;

import com.qimo.common.result.Result;
import com.qimo.pojo.vo.AdminImportTaskStatsVO;
import com.qimo.pojo.vo.AdminLibraryStatsVO;
import com.qimo.pojo.vo.AdminUserStatsVO;
import com.qimo.pojo.vo.AdminUserTrendVO;
import com.qimo.service.admin.AdminStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端只读统计接口。
 */
@RestController
@RequestMapping("/admin/stats")
public class AdminStatsController {

    @Autowired
    private AdminStatsService adminStatsService;

    /**
     * 全站用户统计。
     */
    @GetMapping("/users")
    public Result<AdminUserStatsVO> getUserStats() {
        return Result.success(adminStatsService.getUserStats());
    }

    /**
     * 每日新增用户趋势。
     * days 只接受 7 或 30；不传或其他值由业务层按 7 处理。
     */
    @GetMapping("/user-trend")
    public Result<AdminUserTrendVO> getUserTrend(
            @RequestParam(value = "days", required = false) Integer days) {
        return Result.success(adminStatsService.getUserTrend(days));
    }

    /**
     * 全站题库统计。
     */
    @GetMapping("/libraries")
    public Result<AdminLibraryStatsVO> getLibraryStats() {
        return Result.success(adminStatsService.getLibraryStats());
    }

    /**
     * 全站上传任务状态统计。
     */
    @GetMapping("/import-tasks")
    public Result<AdminImportTaskStatsVO> getImportTaskStats() {
        return Result.success(adminStatsService.getImportTaskStats());
    }
}
