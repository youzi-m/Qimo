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

    /** 邮箱（仅 Web 端返回；小程序端不用邮箱，为 null） */
    private String email;

    /** 昵称 */
    private String nickname;

    /** 头像完整地址 */
    private String avatar;

    /** 两端是否已绑定（user.web_id 与 user.wx_id 均非空）；Web、小程序都返回 */
    private Boolean bound;

    /** 小程序端：已绑定的 Web 账号名（webuser.username）；未绑定或 Web 端为 null */
    private String boundUsername;
}
