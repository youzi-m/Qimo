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
 * 答题记录表 answer_record（《03-数据库设计》二.7）。
 * <p>一次作答一行，只增不删；「错了几次」全部从这张表统计。
 * <p>{@code user_id}、{@code library_id} 为冗余字段，统计与错题次数免 join。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("answer_record")
public class AnswerRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话 id */
    private Long sessionId;

    /** 用户 id（冗余） */
    private Long userId;

    /** 题库 id（冗余） */
    private Long libraryId;

    /** 题目 id */
    private Long questionId;

    /** 用户作答（归一化后） */
    private String userAnswer;

    /** 1 正确 0 错误 null 未判分（待补答案的题） */
    private Boolean correct;

    /** 作答时间 */
    private LocalDateTime createTime;

    /** 更新时间（仅答案修正重算会改） */
    private LocalDateTime updateTime;
}
