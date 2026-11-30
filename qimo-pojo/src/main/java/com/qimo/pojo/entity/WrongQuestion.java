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
 * 错题表 wrong_question（《03-数据库设计》二.8）。
 * <p>只存「当前还没消灭的错题」，答对即删（BR-WRONG-02）；不存错误次数，次数由答题记录统计得出。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("wrong_question")
public class WrongQuestion implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 题库 id */
    private Long libraryId;

    /** 题目 id */
    private Long questionId;

    /** 最后一次答错的选项（错题预览用） */
    private String lastAnswer;

    /** 最近答错时间（列表排序用） */
    private LocalDateTime lastWrongTime;

    /** 收录时间 */
    private LocalDateTime createTime;
}
