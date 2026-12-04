package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 修改昵称入参。
 */
@Data
public class UpdateNicknameDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新昵称，2–16 字 */
    @NotBlank(message = "请输入新昵称")
    private String nickname;
}
