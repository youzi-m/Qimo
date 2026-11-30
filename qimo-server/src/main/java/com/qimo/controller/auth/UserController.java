package com.qimo.controller.auth;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.UpdateProfileDTO;
import com.qimo.pojo.vo.UserVO;
import com.qimo.service.auth.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 用户接口（《04-接口设计》§3）。
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    /** 获取当前用户（3.1） */
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(authService.getCurrentUser());
    }

    /** 修改密码（3.2） */
    @PostMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        authService.changePassword(dto);
        return Result.success();
    }

    /** 更新资料：昵称与头像中的一个或两个（3.3） */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody UpdateProfileDTO dto) {
        authService.updateProfile(dto);
        return Result.success();
    }

    /** 上传自定义头像（3.4） */
    @PostMapping("/avatar/upload")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.success(Map.of("avatar", authService.uploadAvatar(file)));
    }
}
