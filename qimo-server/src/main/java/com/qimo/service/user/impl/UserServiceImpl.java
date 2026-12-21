package com.qimo.service.user.impl;

import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.user.AuthMapper;
import com.qimo.mapper.user.UserMapper;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.UpdateAvatarDTO;
import com.qimo.pojo.dto.UpdateEmailDTO;
import com.qimo.pojo.dto.UpdateNicknameDTO;
import com.qimo.pojo.dto.UpdateUsernameDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.entity.WechatUser;
import com.qimo.service.user.UserService;
import com.qimo.infra.auth.UserTokenService;
import com.qimo.infra.mail.EmailCodeService;
import com.qimo.infra.oss.OssStorage;
import com.qimo.util.AvatarUrlBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * 用户资料业务。
 */
@Slf4j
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

    @Autowired
    private OssStorage ossStorage;

    @Autowired
    private UserTokenService userTokenService;

    @Autowired
    private EmailCodeService emailCodeService;

    /**
     * 修改密码。
     * 仅 Web 账号支持：微信用户没有密码，正常界面不会走到这里。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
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

        // 5. 注销其他会话，当前会话保留
        userTokenService.revokeOtherSessions(UserContext.getUserId(), UserContext.getTokenId());
    }

    /**
     * 修改用户名。
     * 新旧相同（忽略大小写）直接成功；并发同名由唯一索引兜底，冲突转 A0105。
     */
    @Override
    public String updateUsername(UpdateUsernameDTO dto) {
        //查询当前 Web 账号行
        String username = dto.getUsername();

        // 1. 格式：2–20 位，只允许字母、数字、下划线
        if (username.length() < 2 || username.length() > 20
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
     * 修改昵称。
     * 仅小程序账号支持：格式校验通过后更新 wechatuser.nickname，返回新昵称。
     * 昵称允许重名，不查重。
     */
    @Override
    public String updateNickname(UpdateNicknameDTO dto) {
        String nickname = dto.getNickname();

        // 1. 格式：1–16 字
        if (nickname.isEmpty() || nickname.length() > 16) {
            throw new BaseException(CodeEnum.NICKNAME_INVALID);
        }

        // 2. 查当前微信账号行
        WechatUser wechatUser = getCurrentWechatUser();

        // 3. 更新昵称
        wechatUser.setNickname(nickname);
        wechatUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateWechatUser(wechatUser);
        return nickname;
    }

    /**
     * 上传头像。
     * 仅小程序账号支持：校验通过后原图直传 OSS，库存完整 URL。
     * 先传 OSS 再更库，库失败删新对象防孤儿；成功后尽力清旧图。
     */
    @Override
    public String uploadAvatar(MultipartFile file) {
        // 1. 取当前微信账号（内含 MINI 端校验）
        WechatUser wechatUser = getCurrentWechatUser();

        // 2. 非空、大小 ≤2MB
        if (file == null || file.isEmpty()) {
            throw new BaseException(CodeEnum.AVATAR_FILE_EMPTY);
        }
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new BaseException(CodeEnum.AVATAR_FILE_TOO_LARGE);
        }

        // 3. 格式：扩展名 + MIME 双重校验
        // 3.1 校验文件名（忽略大小写）
        String name = (file.getOriginalFilename() == null ? "" : file.getOriginalFilename()).toLowerCase();
        // 3.2 校验 MIME 防止上传非图片文件改扩展名
        String mime = file.getContentType();
        boolean isPng = name.endsWith(".png") && "image/png".equals(mime);
        boolean isJpg = (name.endsWith(".jpg") || name.endsWith(".jpeg")) && "image/jpeg".equals(mime);
        if (!isPng && !isJpg) {
            throw new BaseException(CodeEnum.AVATAR_TYPE_INVALID);
        }

        // 4. 读字节，原图直传 OSS（png 存 .png，jpg 统一存 .jpg；时间戳防重名）
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            log.warn("头像文件读取失败: {}", ex.getMessage());
            throw new BaseException(CodeEnum.AVATAR_TYPE_INVALID);
        }
        String newUrl = ossStorage.uploadAvatar(wechatUser.getId(), bytes,
                isPng ? "png" : "jpg", isPng ? "image/png" : "image/jpeg");

        // 5. 更新数据库；失败删掉刚传的对象，避免孤儿文件
        String oldUrl = wechatUser.getAvatar();
        wechatUser.setAvatar(newUrl);
        wechatUser.setUpdateTime(LocalDateTime.now());
        try {
            userMapper.updateWechatUser(wechatUser);
        } catch (RuntimeException ex) {
            ossStorage.deleteByUrl(newUrl);
            throw ex;
        }

        // 6. 尽力清理旧头像（只清 qimo/avatar/ 下自己的旧图，默认头像不受影响）
        ossStorage.deleteByUrl(oldUrl);
        return newUrl;
    }

    /**
     * 发送修改邮箱验证码：仅 Web 账号，发到新邮箱。
     * 新邮箱不能与当前邮箱相同（A0118），也不能已被其他账号占用（A0111）。
     * 同邮箱 60 秒冷却、每日次数上限与注册场景各自独立（Redis key 场景 change）。
     */
    @Override
    public void sendChangeEmailCode(String email) {
        WebUser webUser = getCurrentWebUser();
        String normalizedEmail = EmailCodeService.normalizeEmail(email);

        if (normalizedEmail.equals(webUser.getEmail())) {
            throw new BaseException(CodeEnum.EMAIL_SAME);
        }

        WebUser exists = authMapper.selectWebUserByEmail(normalizedEmail);
        if (exists != null) {
            throw new BaseException(CodeEnum.EMAIL_EXISTS);
        }

        emailCodeService.sendChangeCode(normalizedEmail);
    }

    /**
     * 修改邮箱：校验并消费验证码后更新 webuser.email，返回新邮箱。
     * 仅 Web 账号；并发下由 uk_email 唯一索引兜底（DuplicateKeyException 由全局异常处理器转 A0111）。
     * 邮箱不是登录凭证，不注销会话。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String updateEmail(UpdateEmailDTO dto) {
        WebUser webUser = getCurrentWebUser();
        String normalizedEmail = EmailCodeService.normalizeEmail(dto.getEmail());

        if (normalizedEmail.equals(webUser.getEmail())) {
            throw new BaseException(CodeEnum.EMAIL_SAME);
        }

        // 查重要在消费验证码之前，避免重复时白白消耗验证码
        WebUser exists = authMapper.selectWebUserByEmail(normalizedEmail);
        if (exists != null && !exists.getId().equals(webUser.getId())) {
            throw new BaseException(CodeEnum.EMAIL_EXISTS);
        }

        emailCodeService.verifyChangeCode(normalizedEmail, dto.getCode());

        webUser.setEmail(normalizedEmail);
        webUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateWebUser(webUser);
        return normalizedEmail;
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

    /**
     * 取当前登录用户的微信账号行。
     * 仅小程序端可调用；根表缺 wx_id 或账号行缺失都视为越权。
     */
    private WechatUser getCurrentWechatUser() {
        // 仅小程序端可操作用户资料
        if (!ChannelConstant.MINI.equals(UserContext.getChannel())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 查根表拿 wx_id
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null || user.getWxId() == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 查微信账号行
        WechatUser wechatUser = userMapper.selectWechatUserById(user.getWxId());
        if (wechatUser == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }
        return wechatUser;
    }
}
