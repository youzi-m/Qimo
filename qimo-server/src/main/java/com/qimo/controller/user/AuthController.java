package com.qimo.controller.user;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.dto.RegisterDTO;
import com.qimo.pojo.dto.SendEmailCodeDTO;
import com.qimo.pojo.dto.WechatLoginDTO;
import com.qimo.pojo.vo.LoginVO;
import com.qimo.service.user.AuthService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Slf4j
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * 账号密码登录。
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO loginDTO) {
        return Result.success(authService.login(loginDTO));
    }

    /**
     * 小程序微信登录：code 换 openid，首次登录自动建号。
     */
    @PostMapping("/wechat")
    public Result<LoginVO> wechatLogin(@RequestBody @Valid WechatLoginDTO wechatLoginDTO) {
        return Result.success(authService.wechatLogin(wechatLoginDTO));
    }

    /**
     * 账号注册，成功不返回任何数据。
     */
    @PostMapping("/register")
    public Result register(@RequestBody @Valid RegisterDTO registerDTO) {
        authService.register(registerDTO);
        return Result.success();
    }

    /**
     * 发送注册邮箱验证码（6 位数字，5 分钟有效，60 秒内不可重发）。
     */
    @PostMapping("/email/code")
    public Result<Void> sendRegisterEmailCode(@RequestBody @Valid SendEmailCodeDTO dto) {
        authService.sendRegisterEmailCode(dto.getEmail());
        return Result.success();
    }

    /**
     * 退出登录。
     * 删除当前 token 对应的服务端会话，旧 token 立即失效。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }
}
