package com.qimo.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 题库卡片。
 * <p>卡片只展示题数相关数字，不展示正确率。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LibraryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    private Long id;

    /** 题库名称 */
    private String title;

    /** 题库题型：choice 选择题 / fill 填空题 */
    private String questionType;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 总题数 */
    private Integer questionCount;

    /** 有标准答案的题数 */
    private Integer withAnswerCount;

    /** 待补答案的题数 */
    private Integer withoutAnswerCount;
}
