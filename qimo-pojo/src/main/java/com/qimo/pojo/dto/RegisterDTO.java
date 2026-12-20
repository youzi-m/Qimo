package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 注册入参。注册成功不签发 token；邮箱必须通过验证码验证。
 */
@Data
public class RegisterDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 账号：2–20 位；中文、字母、数字、下划线；不可含空格与特殊符号 */
    @NotBlank(message = "请输入账号")
    private String username;

    /** 密码：6–32 位 */
    @NotBlank(message = "请输入密码")
    private String password;

    /** 注册邮箱（必填，必须先通过邮箱验证码验证） */
    @NotBlank(message = "请输入邮箱")
    @Size(max = 128, message = "邮箱长度不能超过128位")
    private String email;

    /** 6 位数字邮箱验证码 */
    @NotBlank(message = "请输入验证码")
    @Pattern(regexp = "\\d{6}", message = "请输入 6 位数字验证码")
    private String code;
}
