package com.qimo.controller.user;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.SendEmailCodeDTO;
import com.qimo.pojo.dto.UpdateAvatarDTO;
import com.qimo.pojo.dto.UpdateEmailDTO;
import com.qimo.pojo.dto.UpdateNicknameDTO;
import com.qimo.pojo.dto.UpdateUsernameDTO;
import com.qimo.pojo.dto.BindDTO;
import com.qimo.pojo.vo.BindCodeVO;
import com.qimo.pojo.vo.BindStatusVO;
import com.qimo.pojo.vo.BindVO;
import com.qimo.service.user.AccountBindService;
import com.qimo.service.user.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户接口。
 */
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private AccountBindService accountBindService;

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

    /**
     * 修改昵称。
     */
    @PutMapping("/nickname")
    public Result<String> updateNickname(@RequestBody @Valid UpdateNicknameDTO dto) {
        String nickname = userService.updateNickname(dto);
        return Result.success(nickname);
    }

    /**
     * 上传头像。
     */
    @PostMapping("/avatar/upload")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.success(userService.uploadAvatar(file));
    }

    /**
     * 发送修改邮箱验证码（Web，发到新邮箱）。
     */
    @PostMapping("/email/code")
    public Result<Void> sendChangeEmailCode(@RequestBody @Valid SendEmailCodeDTO dto) {
        userService.sendChangeEmailCode(dto.getEmail());
        return Result.success();
    }

    /**
     * 修改邮箱（Web）。
     */
    @PutMapping("/email")
    public Result<String> updateEmail(@RequestBody @Valid UpdateEmailDTO dto) {
        return Result.success(userService.updateEmail(dto));
    }

    /**
     * 生成绑定码（Web，账号互通）。
     */
    @PostMapping("/bind-code")
    public Result<BindCodeVO> createBindCode() {
        return Result.success(accountBindService.createBindCode());
    }

    /**
     * 提交绑定码（小程序，账号互通）。
     */
    @PostMapping("/bind")
    public Result<BindVO> bind(@RequestBody @Valid BindDTO dto) {
        return Result.success(accountBindService.bind(dto));
    }

    /**
     * 查询绑定状态（Web、小程序共用，账号互通）。
     * 不接入 IP 限流：Web 绑定弹窗会每 3 秒轮询一次。
     */
    @GetMapping("/bind-status")
    public Result<BindStatusVO> bindStatus() {
        return Result.success(accountBindService.bindStatus());
    }
}
