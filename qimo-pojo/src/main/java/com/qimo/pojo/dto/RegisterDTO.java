package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 注册入参（《04-接口设计》2.1）。注册成功不签发 token。
 */
@Data
public class RegisterDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 账号：3–20 位；中文、字母、数字、下划线；不可含空格与特殊符号 */
    @NotBlank(message = "请输入账号")
    private String username;

    /** 密码：6–32 位 */
    @NotBlank(message = "请输入密码")
    private String password;
}
