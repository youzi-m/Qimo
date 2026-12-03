package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 修改用户名入参。
 */
@Data
public class UpdateUsernameDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新用户名 */
    @NotBlank(message = "请输入新用户名")
    private String username;
}
