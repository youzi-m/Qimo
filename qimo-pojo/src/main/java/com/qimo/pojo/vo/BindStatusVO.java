package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 账号互通绑定状态（Web、小程序共用）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BindStatusVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 两端是否已绑定（user.web_id 与 user.wx_id 均非空） */
    private Boolean bound;

    /** 小程序端：已绑定的 Web 账号名；未绑定或 Web 端为 null */
    private String boundUsername;
}
