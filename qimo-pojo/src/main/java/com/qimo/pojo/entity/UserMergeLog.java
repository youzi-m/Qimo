package com.qimo.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账号合并日志。
 * 成功合并时写一行，只记统计、不存业务明细。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_merge_log")
public class UserMergeLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 被合并掉的 user 根 id（已删除） */
    private Long fromUserId;

    /** 保留的 user 根 id（Web 主账号） */
    private Long toUserId;

    /** 迁移的题库数 */
    private Integer libraryCount;

    /** 迁移的题目数 */
    private Integer questionCount;

    /** 合并时间 */
    private LocalDateTime createTime;
}
