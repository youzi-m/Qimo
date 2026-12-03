package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 修改头像入参。
 */
@Data
public class UpdateAvatarDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 预设头像编号 */
    @NotBlank(message = "请选择头像")
    private String avatar;
}
