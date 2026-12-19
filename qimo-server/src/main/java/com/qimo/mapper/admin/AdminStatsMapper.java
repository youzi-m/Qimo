package com.qimo.mapper.admin;

import com.qimo.pojo.dto.AdminDailyCountDTO;
import com.qimo.pojo.vo.AdminImportTaskStatsVO;
import com.qimo.pojo.vo.AdminLibraryStatsVO;
import com.qimo.pojo.vo.AdminUserStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端全站只读统计的数据访问。
 */
@Mapper
public interface AdminStatsMapper {

    /**
     * 全站用户统计：单条聚合 SQL，空表也返回一行全 0。
     */
    @Select("""
            SELECT COUNT(*) AS total,
                   COUNT(web_id) AS web,
                   COUNT(wx_id) AS wechat,
                   COUNT(CASE WHEN web_id IS NOT NULL AND wx_id IS NOT NULL THEN 1 END) AS bound
            FROM `user`
            """)
    AdminUserStatsVO selectUserStats();

    /**
     * 按自然日统计新增用户数；SQL 见 mapper/admin/AdminStatsMapper.xml。
     */
    List<AdminDailyCountDTO> countUsersByDay(@Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end);

    /**
     * 按自然日统计新增 Web 账号数；SQL 见 mapper/admin/AdminStatsMapper.xml。
     */
    List<AdminDailyCountDTO> countWebUsersByDay(@Param("start") LocalDateTime start,
                                                @Param("end") LocalDateTime end);

    /**
     * 按自然日统计新增微信账号数；SQL 见 mapper/admin/AdminStatsMapper.xml。
     */
    List<AdminDailyCountDTO> countWechatUsersByDay(@Param("start") LocalDateTime start,
                                                   @Param("end") LocalDateTime end);

    /**
     * 全站题库统计：题库总数、题目总数及题型分布。
     * SQL 见 mapper/admin/AdminStatsMapper.xml。
     */
    AdminLibraryStatsVO selectLibraryStats();

    /**
     * 全站上传任务状态统计。
     * SQL 见 mapper/admin/AdminStatsMapper.xml。
     */
    AdminImportTaskStatsVO selectImportTaskStats();
}
