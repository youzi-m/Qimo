package com.qimo.common.constant;

/**
 * 登录来源（JWT 载荷里的 channel）。
 * Web 端账号密码登录为 WEB，小程序微信登录为 MINI。
 * 前端不解析这个值，只给后端区分来源用。
 */
public final class ChannelConstant {

    private ChannelConstant() {
    }

    /** Web 端账号密码登录 */
    public static final String WEB = "WEB";

    /** 小程序微信登录 */
    public static final String MINI = "MINI";
}
