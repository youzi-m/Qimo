package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 修改邮箱入参。新邮箱必须先用修改邮箱验证码验证。
 */
@Data
public class UpdateEmailDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新邮箱 */
    @NotBlank(message = "请输入邮箱")
    @Size(max = 128, message = "邮箱长度不能超过128位")
    private String email;

    /** 6 位数字验证码（发到新邮箱，场景 change） */
    @NotBlank(message = "请输入验证码")
    @Pattern(regexp = "\\d{6}", message = "请输入 6 位数字验证码")
    private String code;
}
