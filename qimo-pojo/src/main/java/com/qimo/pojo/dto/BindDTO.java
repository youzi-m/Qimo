package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 提交绑定码入参。
 */
@Data
public class BindDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Web 端生成的 6 位绑定码 */
    @NotBlank(message = "请输入绑定码")
    @Pattern(regexp = "\\d{6}", message = "绑定码为 6 位数字")
    private String bindCode;
}
