package com.qimo.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 7.4 错题分页的查询行：题目展示字段 + 该题最后一次错误答案。
 * <p>只用于 Service 内部承接 SQL 结果，不出接口。
 * <p>{@code options} 仍是入库时的 JSON 串，由 {@code com.qimo.json.OptionJson} 解析成列表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WrongQuestionRow implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题目 id */
    private Long questionId;

    /** 题库内原始题号 */
    private Integer seq;

    /** 题干 */
    private String stem;

    /** 题型：choice 选择题 / fill 填空题 */
    private String type;

    /** 选项 JSON 串 */
    private String options;

    /** 最后一次错误答案（归一化后的值） */
    private String lastWrongAnswer;

    /** 正确答案，待补答案的题为 null */
    private String correctAnswer;
}
