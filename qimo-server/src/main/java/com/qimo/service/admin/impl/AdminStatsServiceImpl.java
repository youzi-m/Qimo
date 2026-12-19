package com.qimo.service.admin.impl;

import com.qimo.mapper.admin.AdminStatsMapper;
import com.qimo.pojo.dto.AdminDailyCountDTO;
import com.qimo.pojo.vo.AdminImportTaskStatsVO;
import com.qimo.pojo.vo.AdminLibraryStatsVO;
import com.qimo.pojo.vo.AdminUserStatsVO;
import com.qimo.pojo.vo.AdminUserTrendItemVO;
import com.qimo.pojo.vo.AdminUserTrendVO;
import com.qimo.service.admin.AdminStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端统计业务实现。
 */
@Service
public class AdminStatsServiceImpl implements AdminStatsService {

    /** 统计口径统一按上海时区的自然日划分，不依赖服务器默认时区 */
    private static final ZoneId STATS_ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private AdminStatsMapper adminStatsMapper;

    /** 查询全站用户指标卡数据。 */
    @Override
    public AdminUserStatsVO getUserStats() {
        return adminStatsMapper.selectUserStats();
    }

    /**
     * 查询每日新增用户趋势。
     * 业务层负责计算自然日区间、分别查询三条线，并把没有数据的日期补 0。
     */
    @Override
    public AdminUserTrendVO getUserTrend(Integer days) {
        // 只接受 7 或 30；不传、传其他整数时都按 7 处理
        int actualDays = (days != null && (days == 7 || days == 30)) ? days : 7;

        // 统计最近 actualDays 天并包含今天，例如今天为 12-19、actualDays=7 时从 12-13 开始
        // 查询区间采用左闭右开：[起始日 00:00, 明天 00:00)，避免漏掉今天或重复计算边界
        LocalDate today = LocalDate.now(STATS_ZONE);
        LocalDate firstDate = today.minusDays(actualDays - 1L);
        LocalDateTime start = firstDate.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        // 三条线分别查询：user / webuser / wechatuser 的 create_time 独立计数，
        // total 不等于 web + wechat；数据库中只返回有新增的日期
        Map<LocalDate, Integer> totalByDate =
                toCountMap(adminStatsMapper.countUsersByDay(start, end));
        Map<LocalDate, Integer> webByDate =
                toCountMap(adminStatsMapper.countWebUsersByDay(start, end));
        Map<LocalDate, Integer> wechatByDate =
                toCountMap(adminStatsMapper.countWechatUsersByDay(start, end));

        // 遍历完整日期区间并按日期升序组装；某天无数据时三个值都补 0，保证返回固定 days 条
        List<AdminUserTrendItemVO> trend = new ArrayList<>(actualDays);
        for (int i = 0; i < actualDays; i++) {
            LocalDate date = firstDate.plusDays(i);
            trend.add(AdminUserTrendItemVO.builder()
                    .date(date.toString())
                    .total(totalByDate.getOrDefault(date, 0))
                    .web(webByDate.getOrDefault(date, 0))
                    .wechat(wechatByDate.getOrDefault(date, 0))
                    .build());
        }

        return AdminUserTrendVO.builder()
                .days(actualDays)
                .trend(trend)
                .build();
    }

    /**
     * 将按日统计结果转成「日期 -> 数量」映射，方便后续按日期补 0。
     */
    private Map<LocalDate, Integer> toCountMap(List<AdminDailyCountDTO> rows) {
        if (rows == null || rows.isEmpty()) {
            return Map.of();
        }

        Map<LocalDate, Integer> result = new HashMap<>();
        for (AdminDailyCountDTO row : rows) {
            if (row.getStatDate() != null) {
                result.put(row.getStatDate(), row.getDailyCount());
            }
        }
        return result;
    }

    /**
     * 查询全站题库统计：题库总数、题目总数及题型分布。
     */
    @Override
    public AdminLibraryStatsVO getLibraryStats() {
        return adminStatsMapper.selectLibraryStats();
    }

    /**
     * 查询全站上传任务状态统计。
     */
    @Override
    public AdminImportTaskStatsVO getImportTaskStats() {
        return adminStatsMapper.selectImportTaskStats();
    }
}
