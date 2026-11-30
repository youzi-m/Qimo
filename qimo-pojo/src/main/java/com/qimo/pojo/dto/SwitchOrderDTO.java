package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 切换出题顺序入参（《04-接口设计》6.1）。
 */
@Data
public class SwitchOrderDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** SEQUENTIAL / RANDOM */
    @NotBlank(message = "出题顺序不能为空")
    private String orderMode;
}
