package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 题号面板出参（《04-接口设计》6.5），全量返回，前端直接渲染。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizItemsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 总题数 */
    private Integer total;

    /** 每个位置的状态 */
    private List<QuizItemVO> items;
}
