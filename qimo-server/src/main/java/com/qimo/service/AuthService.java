package com.qimo.service;

import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.dto.RegisterDTO;
import com.qimo.pojo.vo.LoginVO;

/**
 * 认证业务。
 */
public interface AuthService {

    /**
     * 账号密码登录。
     *
     * @param loginDTO 登录入参
     * @return 登录凭证与用户信息
     */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 账号注册。
     *
     * @param registerDTO 注册入参
     */
    void register(RegisterDTO registerDTO);
}
