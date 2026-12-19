package com.qimo.service.admin;

import com.qimo.pojo.dto.AdminLoginDTO;
import com.qimo.pojo.vo.AdminLoginVO;

/**
 * 管理员认证业务。
 */
public interface AdminAuthService {

    /**
     * 管理员账号密码登录。
     *
     * @param loginDTO 管理员登录入参
     * @return 管理员 token 与当前管理员信息
     */
    AdminLoginVO login(AdminLoginDTO loginDTO);

    /**
     * 退出登录：注销当前管理员 token。
     */
    void logout();
}
