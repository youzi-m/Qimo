package com.qimo.service.impl;

import com.qimo.common.constant.AvatarConstant;
import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.AuthMapper;
import com.qimo.mapper.UserMapper;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.UpdateAvatarDTO;
import com.qimo.pojo.dto.UpdateUsernameDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.service.UserService;
import com.qimo.support.AvatarUrlBuilder;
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

    @Autowired
    private AuthMapper authMapper;

    @Autowired
    private AvatarUrlBuilder avatarUrlBuilder;

    /**
     * 修改密码。
     * 仅 Web 账号支持：微信用户没有密码，正常界面不会走到这里。
     */
    @Override
    public void changePassword(ChangePasswordDTO dto) {
        //查询当前 Web 账号行
        WebUser webUser = getCurrentWebUser();

        // 1. 验证原密码
        if (!passwordEncoder.matches(dto.getOldPassword(), webUser.getPasswordHash())) {
            throw new BaseException(CodeEnum.OLD_PASSWORD_WRONG);
        }

        // 2. 新密码不能与原密码相同
        if (dto.getNewPassword().equals(dto.getOldPassword())) {
            throw new BaseException(CodeEnum.PASSWORD_SAME);
        }

        // 3. 新密码长度
        if (dto.getNewPassword().length() < 6 || dto.getNewPassword().length() > 32) {
            throw new BaseException(CodeEnum.PASSWORD_INVALID);
        }

        // 4. 更新密码
        webUser.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        webUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateWebUser(webUser);
    }

    /**
     * 修改用户名。
     * 新旧相同（忽略大小写）直接成功；并发同名由唯一索引兜底，冲突转 A0105。
     */
    @Override
    public String updateUsername(UpdateUsernameDTO dto) {
        //查询当前 Web 账号行
        String username = dto.getUsername();

        // 1. 格式：3–20 位，只允许字母、数字、下划线
        if (username.length() < 3 || username.length() > 20
                || username.matches(".*[^\\u4e00-\\u9fa5a-zA-Z0-9_].*")) {
            throw new BaseException(CodeEnum.USERNAME_INVALID);
        }

        WebUser webUser = getCurrentWebUser();

        // 2. 新旧相同（忽略大小写，库排序也是 ai_ci），直接成功
        if (webUser.getUsername().equalsIgnoreCase(username)) {
            return username;
        }

        // 3. 查重
        WebUser exists = authMapper.selectWebUserByUsername(username);
        if (exists != null && !exists.getId().equals(webUser.getId())) {
            throw new BaseException(CodeEnum.USERNAME_EXISTS);
        }

        // 4. 更新
        webUser.setUsername(username);
        webUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateWebUser(webUser);
        return username;
    }

    /**
     * 修改头像。
     * 库里存编号 01–05，出参拼成完整地址。
     */
    @Override
    public String updateAvatar(UpdateAvatarDTO dto) {
        // 1. 编号必须是 01–05
        if (!dto.getAvatar().matches("0[1-5]")) {
            throw new BaseException(CodeEnum.AVATAR_INVALID);
        }

        //查询当前 Web 账号行
        WebUser webUser = getCurrentWebUser();

        // 2. 库里存编号
        webUser.setAvatar(dto.getAvatar());
        webUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateWebUser(webUser);

        // 3. 返回完整地址
        return avatarUrlBuilder.toUrl(webUser.getAvatar());
    }

    /**
     * 取当前登录用户的 Web 账号行。
     * 仅 Web 端可调用；根表缺 web_id 或账号行缺失都视为越权。
     */
    private WebUser getCurrentWebUser() {
        // 仅 Web 端可操作用户资料
        if (!ChannelConstant.WEB.equals(UserContext.getChannel())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 查根表拿 web_id
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null || user.getWebId() == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 查 Web 账号行
        WebUser webUser = userMapper.selectWebUserById(user.getWebId());
        if (webUser == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }
        return webUser;
    }
}
