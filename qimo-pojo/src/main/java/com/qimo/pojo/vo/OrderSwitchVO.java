package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** 切换出题顺序的返回。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSwitchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 切换后的出题顺序：SEQUENTIAL / RANDOM */
    private String orderMode;

    /** 切换后应跳到的题号；全部答完时为 null */
    private Integer nextPosition;
}
