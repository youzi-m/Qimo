package com.qimo.controller.admin;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.AdminLoginDTO;
import com.qimo.pojo.vo.AdminLoginVO;
import com.qimo.service.admin.AdminAuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端认证接口。
 */
@RestController
@RequestMapping("/admin")
public class AdminAuthController {

    @Autowired
    private AdminAuthService adminAuthService;

    /**
     * 管理员账号密码登录。
     */
    @PostMapping("/login")
    public Result<AdminLoginVO> login(@RequestBody @Valid AdminLoginDTO loginDTO) {
        return Result.success(adminAuthService.login(loginDTO));
    }

    /**
     * 管理员退出登录。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        adminAuthService.logout();
        return Result.success();
    }
}
