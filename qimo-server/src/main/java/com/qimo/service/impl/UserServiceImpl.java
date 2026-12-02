package com.qimo.service.impl;

import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.UserMapper;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户资料业务。
 */
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserMapper userMapper;

    /**
     * 修改密码。
     * 仅 Web 账号支持：微信用户没有密码，正常界面不会走到这里。
     */
    @Override
    public void changePassword(ChangePasswordDTO dto) {
        // 1. 防御：仅 Web 端可改密
        if (!ChannelConstant.WEB.equals(UserContext.getChannel())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 查根表拿 web_id
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null || user.getWebId() == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 查 Web 账号行
        WebUser webUser = userMapper.selectWebUserById(user.getWebId());
        if (webUser == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 4. 验证原密码
        if (!passwordEncoder.matches(dto.getOldPassword(), webUser.getPasswordHash())) {
            throw new BaseException(CodeEnum.OLD_PASSWORD_WRONG);
        }

        // 5. 新密码不能与原密码相同
        if (dto.getNewPassword().equals(dto.getOldPassword())) {
            throw new BaseException(CodeEnum.PASSWORD_SAME);
        }

        // 6. 新密码长度
        if (dto.getNewPassword().length() < 6 || dto.getNewPassword().length() > 32) {
            throw new BaseException(CodeEnum.PASSWORD_INVALID);
        }

        // 7. 更新密码
        webUser.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        webUser.setUpdateTime(LocalDateTime.now());
        userMapper.updatePassword(webUser);
    }
}
