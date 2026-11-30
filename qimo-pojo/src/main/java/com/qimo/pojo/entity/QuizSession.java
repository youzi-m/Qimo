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
 * 刷题会话表 quiz_session（《03-数据库设计》二.5）。
 * <p>同一用户同一题库同时只允许一条「进行中」记录（BR-SESSION-01）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("quiz_session")
public class QuizSession implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 题库 id */
    private Long libraryId;

    /** 会话状态，见 SessionStatusEnum：0 进行中 1 已结束 */
    private Integer status;

    /** 出题顺序，见 OrderModeEnum：0 顺序 1 随机 */
    private Integer orderMode;

    /** 本次总题数 */
    private Integer total;

    /** 结束时间，进行中为 null */
    private LocalDateTime finishTime;

    /** 创建时间（即开始时间） */
    private LocalDateTime createTime;
}
