package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 错题次数排行的一项（《04-接口设计》8.2）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopWrongVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库内题号 */
    private Integer seq;

    /** 答错次数 */
    private Integer count;
}
