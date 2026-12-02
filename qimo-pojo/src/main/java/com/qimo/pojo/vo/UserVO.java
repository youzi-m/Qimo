package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 用户信息。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 id */
    private Long id;

    /** 账号 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 头像完整地址 */
    private String avatar;
}
