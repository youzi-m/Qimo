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
 * 题库表。
 * <p>一次 docx 导入产出一条记录，标题取上传文件名且不可修改。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("library")
public class Library implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 id */
    private Long userId;

    /** 题库名称（取文件名，不可改） */
    private String title;

    /** 题库题型：choice 选择题 / fill 填空题 */
    private String questionType;

    /** 题目数量（冗余字段，删单题时同步减 1） */
    private Integer questionCount;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
