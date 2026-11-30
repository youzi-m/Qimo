package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 微信登录出参（《04-接口设计》2.4）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WechatLoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** JWT */
    private String token;

    /** 用户 id */
    private Long userId;

    /** 昵称，可能为空 */
    private String nickname;

    /** 账号，微信用户为自动生成的 wx_xxxxxx */
    private String username;

    /** 头像 URL */
    private String avatar;
}
