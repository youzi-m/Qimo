package com.qimo.service;

import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.UpdateAvatarDTO;
import com.qimo.pojo.dto.UpdateUsernameDTO;

/**
 * 用户资料业务。
 */
public interface UserService {

    /**
     * 修改密码。
     *
     * @param dto 原密码与新密码
     */
    void changePassword(ChangePasswordDTO dto);

    /**
     * 修改用户名。
     *
     * @param dto 新用户名
     * @return 修改后的用户名
     */
    String updateUsername(UpdateUsernameDTO dto);

    /**
     * 修改头像。
     *
     * @param dto 预设头像编号
     * @return 头像完整地址
     */
    String updateAvatar(UpdateAvatarDTO dto);
}
