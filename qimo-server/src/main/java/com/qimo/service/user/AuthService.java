package com.qimo.service.user;

import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.dto.RegisterDTO;
import com.qimo.pojo.dto.WechatLoginDTO;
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

    /**
     * 发送注册邮箱验证码（6 位，5 分钟有效）。
     *
     * @param email 注册邮箱
     */
    void sendRegisterEmailCode(String email);

    /**
     * 小程序微信登录：code 换 openid，首次登录自动建号。
     *
     * @param wechatLoginDTO 微信登录入参
     * @return 登录凭证与用户信息
     */
    LoginVO wechatLogin(WechatLoginDTO wechatLoginDTO);

    /**
     * 退出登录：删除当前 token 对应的服务端会话，旧 token 立即失效。
     */
    void logout();
}
