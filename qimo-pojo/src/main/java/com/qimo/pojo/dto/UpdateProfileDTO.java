package com.qimo.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 更新资料入参（《04-接口设计》3.3）。只更新传了的字段。
 */
@Data
public class UpdateProfileDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 昵称，2–16 字 */
    private String nickname;

    /** 预设头像编号 01–05，不接受 URL */
    private String avatar;
}
