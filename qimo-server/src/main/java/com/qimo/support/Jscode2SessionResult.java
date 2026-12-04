package com.qimo.support;

import lombok.Data;

import java.io.Serializable;

/**
 * 微信 jscode2session 响应。
 * 由 Spring 内置的 Jackson 反序列化，本类不出现任何 Jackson 类型，Jackson 2 / 3 均可用。
 * 成功时返回 openid；失败时只有 errcode / errmsg。
 * session_key 不接收：按接口文档约定不落库、不下发。
 */
@Data
public class Jscode2SessionResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户唯一标识 */
    private String openid;

    /** 错误码，成功时无此字段 */
    private Integer errcode;

    /** 错误信息 */
    private String errmsg;
}
