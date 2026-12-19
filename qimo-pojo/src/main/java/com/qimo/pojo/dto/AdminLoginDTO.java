package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理员登录入参。
 */
@Data
public class AdminLoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 管理员账号 */
    @NotBlank(message = "请输入账号和密码")
    private String username;

    /** 密码 */
    @NotBlank(message = "请输入账号和密码")
    private String password;
}
