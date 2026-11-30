package com.qimo.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 题目顺序表 session_question（《03-数据库设计》二.6）。
 * <p>开始刷题时把本次顺序写死，之后翻页、跳题、刷新都只读这张表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("session_question")
public class SessionQuestion implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话 id */
    private Long sessionId;

    /** 题目 id */
    private Long questionId;

    /** 会话内位置，从 1 起；切换顺序时只重排未作答部分 */
    private Integer position;
}
