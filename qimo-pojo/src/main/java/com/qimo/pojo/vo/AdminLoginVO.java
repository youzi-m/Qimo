package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 管理员登录返回结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 管理员登录凭证 */
    private String token;

    /** 当前管理员信息 */
    private AdminVO admin;
}
