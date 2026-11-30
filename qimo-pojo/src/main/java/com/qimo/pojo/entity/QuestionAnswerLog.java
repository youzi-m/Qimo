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
 * 答案修正记录表 question_answer_log（《03-数据库设计》二.9）。
 * <p>每次修正标准答案都留一条旧值快照（BR-FIX-02）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("question_answer_log")
public class QuestionAnswerLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 题目 id */
    private Long questionId;

    /** 原答案，可为空 */
    private String oldAnswer;

    /** 新答案 */
    private String newAnswer;

    /** 操作人 id */
    private Long operatorId;

    /** 修正时间 */
    private LocalDateTime editTime;

    /** 创建时间 */
    private LocalDateTime createTime;
}
