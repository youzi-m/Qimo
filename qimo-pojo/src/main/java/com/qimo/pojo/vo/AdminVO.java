package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 当前登录管理员的展示信息。
 * 只包含管理端顶栏需要的字段，不返回密码哈希。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 管理员 id */
    private Long id;

    /** 管理员账号 */
    private String username;
}
