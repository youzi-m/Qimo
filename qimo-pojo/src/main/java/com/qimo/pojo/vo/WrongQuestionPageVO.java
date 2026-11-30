package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 某题库错题列表出参（《04-接口设计》7.4）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WrongQuestionPageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库名称，页面标题 */
    private String libraryTitle;

    /** 该题库错题数 */
    private Integer wrongCount;

    /** 当前页码 */
    private Integer page;

    /** 每页条数 */
    private Integer size;

    /** 错题列表，按题库原题号升序 */
    private List<WrongQuestionVO> list;
}
