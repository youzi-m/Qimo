package com.qimo.controller.auth;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.dto.RegisterDTO;
import com.qimo.pojo.dto.WechatLoginDTO;
import com.qimo.pojo.vo.LoginVO;
import com.qimo.pojo.vo.WechatLoginVO;
import com.qimo.service.auth.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（《04-接口设计》§2）。
 * <p>本组接口免鉴权：注册、登录、微信登录。
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 注册：创建账号，不签发 token（2.1） */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return Result.success();
    }

    /** 登录：成功后签发 token（2.2） */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    /** 退出登录：注销当前 token，使其立即失效（2.3） */
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    /** 微信登录：code 换 openid，首次登录自动建号（2.4） */
    @PostMapping("/wechat")
    public Result<WechatLoginVO> wechatLogin(@Valid @RequestBody WechatLoginDTO dto) {
        return Result.success(authService.wechatLogin(dto));
    }
}
