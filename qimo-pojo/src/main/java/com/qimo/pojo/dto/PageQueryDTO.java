package com.qimo.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用分页入参（《04-接口设计》1.6）。
 * <p>page 从 1 开始；size 默认值与上限由各接口自行约束。
 */
@Data
public class PageQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 页码，从 1 开始，默认 1 */
    private Integer page = 1;

    /** 每页条数，默认值由各接口约定 */
    private Integer size;
}
