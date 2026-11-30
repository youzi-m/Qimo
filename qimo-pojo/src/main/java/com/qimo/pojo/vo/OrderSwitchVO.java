package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 切换出题顺序出参（《04-接口设计》6.1）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSwitchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 切换后的出题顺序 */
    private String orderMode;

    /** 切换后应跳到的题号（第一道未答题）；全部答完时为 null */
    private Integer nextPosition;
}
