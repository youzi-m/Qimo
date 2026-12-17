package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 题库预览中的题目。
 * <p>不返回 analysis：解析入库但任何界面都不展示。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题目 id，修正与删除要用 */
    private Long id;

    /** 题库内原始题号 */
    private Integer seq;

    /** 题干 */
    private String stem;

    /** 题型：choice 选择题 / fill 填空题 */
    private String type;

    /** 选项 */
    private List<OptionVO> options;

    /** 正确答案，待补答案时为 null */
    private String answer;

    /** 是否修正过答案，answer_edit_time 非空即为 true */
    private Boolean fixed;
}
