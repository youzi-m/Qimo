package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 账号密码登录入参（《04-接口设计》2.2）。
 */
@Data
public class LoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 账号 */
    @NotBlank(message = "请输入账号")
    private String username;

    /** 密码 */
    @NotBlank(message = "请输入密码")
    private String password;
}
