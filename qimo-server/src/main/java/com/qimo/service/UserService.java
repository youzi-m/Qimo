package com.qimo.service;

import com.qimo.pojo.dto.ChangePasswordDTO;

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
}
