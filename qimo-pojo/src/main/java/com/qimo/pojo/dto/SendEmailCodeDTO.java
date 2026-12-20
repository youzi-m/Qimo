package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 发送注册邮箱验证码入参。
 */
@Data
public class SendEmailCodeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 注册邮箱 */
    @NotBlank(message = "请输入邮箱")
    @Size(max = 128, message = "邮箱长度不能超过128位")
    private String email;
}
