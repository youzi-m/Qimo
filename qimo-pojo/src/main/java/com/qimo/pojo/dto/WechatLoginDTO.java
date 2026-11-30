package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 小程序微信登录入参（《04-接口设计》2.4）。
 */
@Data
public class WechatLoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** wx.login() 返回的凭证，5 分钟有效、一次性 */
    @NotBlank(message = "缺少登录凭证")
    private String code;

    /** 昵称，2–16 字；仅首次登录时写入 */
    private String nickname;
}
