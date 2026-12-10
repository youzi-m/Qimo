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
 * 题目表。
 * <p>{@code answer} 为 null 表示「待补答案」：可正常刷但不判分。
 * <p>{@code options} 在库中为 JSON，格式 {@code [{"key":"A","text":"..."}]}；
 * 实体层按字符串映射，写入由 {@code com.qimo.json.OptionJson} 完成，不引入 TypeHandler。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("question")
public class Question implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属题库 id */
    private Long libraryId;

    /** 题库内题号，从 1 起，删题后不重排（允许跳号） */
    private Integer seq;

    /** 题型，见 QuestionTypeConstant：choice 选择题 fill 填空题 */
    private String type;

    /** 题干 */
    private String stem;

    /** 选项 JSON 串 */
    private String options;

    /** 标准答案，null 表示待补答案；单选 "A"，多选 "A,C" */
    private String answer;

    /** 解析（仅存储不展示） */
    private String analysis;

    /** 答案最后修正时间，未修正为 null */
    private LocalDateTime answerEditTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
