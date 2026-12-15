package com.qimo.common.constant;

/**
 * 微信登录常量。
 */
public final class WechatConstant {

    private WechatConstant() {
    }

    /** 小程序默认昵称，首次登录写入 wechatuser.nickname */
    public static final String DEFAULT_NICKNAME = "微信用户";

    /** 小程序默认头像完整地址，首次登录写入 wechatuser.avatar（与 002/003 号脚本回填值一致） */
    public static final String DEFAULT_AVATAR = "https://qimoyouzi.oss-cn-hangzhou.aliyuncs.com/static/avatar/wx-default.png";
}
