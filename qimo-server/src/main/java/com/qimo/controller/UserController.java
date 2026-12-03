package com.qimo.controller;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.UpdateAvatarDTO;
import com.qimo.pojo.dto.UpdateUsernameDTO;
import com.qimo.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户接口。
 */
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 修改密码。
     */
    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordDTO dto) {
        userService.changePassword(dto);
        return Result.success();
    }

    /**
     * 修改用户名。
     */
    @PutMapping("/username")
    public Result<String> updateUsername(@RequestBody @Valid UpdateUsernameDTO dto) {
        String username = userService.updateUsername(dto);
        return Result.success(username);
    }

    /**
     * 修改头像。
     */
    @PutMapping("/avatar")
    public Result<String> updateAvatar(@RequestBody @Valid UpdateAvatarDTO dto) {
        String avatar = userService.updateAvatar(dto);
        return Result.success(avatar);
    }
}
