package com.qimo.service.user.impl;

import com.qimo.common.constant.AvatarConstant;
import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.constant.WechatConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.user.AuthMapper;
import com.qimo.mapper.user.UserMapper;
import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.dto.RegisterDTO;
import com.qimo.pojo.dto.WechatLoginDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.entity.WechatUser;
import com.qimo.pojo.vo.LoginVO;
import com.qimo.pojo.vo.UserVO;
import com.qimo.service.user.AuthService;
import com.qimo.infra.auth.UserTokenService;
import com.qimo.infra.wechat.WechatClient;
import com.qimo.infra.mail.EmailCodeService;
import com.qimo.util.AvatarUrlBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 认证业务实现。
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private WechatClient wechatClient;

    @Autowired
    private AuthMapper authMapper;

    @Autowired
    private AvatarUrlBuilder avatarUrlBuilder;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserTokenService userTokenService;

    @Autowired
    private EmailCodeService emailCodeService;

    /**
     * 账号密码登录。
     * 用户不存在和密码错误返回同一个错误码，避免被试探出哪些账号真实存在。
     */
    @Override
    public LoginVO login(LoginDTO loginDTO) {
        // 1. 按账号查 webuser
        WebUser webUser = authMapper.selectWebUserByUsername(loginDTO.getUsername());
        if (webUser == null) {
            throw new BaseException(CodeEnum.LOGIN_FAILED);
        }

        // 2. 校验密码
        if (!passwordEncoder.matches(loginDTO.getPassword(), webUser.getPasswordHash())) {
            throw new BaseException(CodeEnum.LOGIN_FAILED);
        }

        // 3. 用 web_id 查根表
        User user = authMapper.selectUserByWebId(webUser.getId());
        if (user == null) {
            throw new BaseException(CodeEnum.LOGIN_FAILED);
        }

        // 4. 签发 token 并登记 Redis 会话白名单
        String token = userTokenService.createToken(user.getId(), ChannelConstant.WEB);

        // 5. 组装用户信息；bound = 已绑定微信（根表 wx_id 非空），Web 端不返回 boundUsername
        UserVO userVO = UserVO.builder()
                .id(user.getId())
                .username(webUser.getUsername())
                .email(webUser.getEmail())
                .nickname(null)
                .avatar(avatarUrlBuilder.toUrl(webUser.getAvatar()))
                .bound(user.getWxId() != null)
                .build();

        return LoginVO.builder().token(token).user(userVO).build();
    }

    /**
     * 发送注册邮箱验证码。
     * 已注册的邮箱直接返回 A0111；同 IP 的发送频率由 IpRateLimitInterceptor 限制。
     */
    @Override
    public void sendRegisterEmailCode(String email) {
        String normalizedEmail = EmailCodeService.normalizeEmail(email);
        if (authMapper.selectWebUserByEmail(normalizedEmail) != null) {
            throw new BaseException(CodeEnum.EMAIL_EXISTS);
        }
        emailCodeService.sendRegisterCode(normalizedEmail);
    }

    /**
     * 账号注册。
     * 格式与重名校验、邮箱验证码校验通过后，在同一事务里插入 webuser 和 user 两张表。
     * 并发同名请求由数据库唯一索引兜底，冲突异常由全局异常处理器转成提示。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO registerDTO) {
        String username = registerDTO.getUsername();
        String password = registerDTO.getPassword();

        // 1. 校验账号：2–20 位，只允许中文、字母、数字、下划线，出现其他字符就不过
        if (username.length() < 2 || username.length() > 20
                || username.matches(".*[^\\u4e00-\\u9fa5a-zA-Z0-9_].*")) {
            throw new BaseException(CodeEnum.USERNAME_INVALID);
        }

        // 2. 校验密码长度
        if (password.length() < 6 || password.length() > 32) {
            throw new BaseException(CodeEnum.PASSWORD_INVALID);
        }

        // 3. 邮箱规范化并校验格式
        String email = EmailCodeService.normalizeEmail(registerDTO.getEmail());

        // 4. 查重：用户名与邮箱都要在消费验证码之前检查，避免重复时白白消耗验证码
        if (authMapper.selectWebUserByUsername(username) != null) {
            throw new BaseException(CodeEnum.USERNAME_EXISTS);
        }
        if (authMapper.selectWebUserByEmail(email) != null) {
            throw new BaseException(CodeEnum.EMAIL_EXISTS);
        }

        // 5. 校验并消费邮箱验证码（一次性；5 分钟过期；不设输错次数上限）
        emailCodeService.verifyRegisterCode(email, registerDTO.getCode());

        // 6. 插入 webuser
        LocalDateTime now = LocalDateTime.now();
        WebUser webUser = WebUser.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(password)) // 密码使用BCrypt 哈希
                .email(email)
                .avatar(AvatarConstant.DEFAULT_PRESET)
                .createTime(now)
                .updateTime(now)
                .build();
        authMapper.insertWebUser(webUser);

        // 7. 插入根表，web_id 指向上一步的 id
        User user = User.builder()
                .webId(webUser.getId())
                .createTime(now)
                .updateTime(now)
                .build();
        authMapper.insertUser(user);
    }

    /**
     * 小程序微信登录。
     * code 换 openid 后按新老用户分流：老用户直接取资料；新用户在同一事务里
     * 先插 wechatuser（默认昵称「微信用户」+ 默认头像完整 URL）再插 user 根表。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO wechatLogin(WechatLoginDTO wechatLoginDTO) {
        // 1. code 换 openid
        String openid = wechatClient.code2Session(wechatLoginDTO.getCode());

        // 2. 查微信账号，判断新老用户
        WechatUser wechatUser = authMapper.selectWechatUserByOpenid(openid);
        User user = new User();
        if (wechatUser == null) {
            // 3. 新用户：同一事务插入 wechatuser 和 user 根表
            LocalDateTime now = LocalDateTime.now();
            wechatUser = WechatUser.builder()
                    .openid(openid)
                    .nickname(WechatConstant.DEFAULT_NICKNAME)
                    .avatar(WechatConstant.DEFAULT_AVATAR)
                    .createTime(now)
                    .updateTime(now)
                    .build();
            authMapper.insertWechatUser(wechatUser);

            user = User.builder()
                    .wxId(wechatUser.getId())
                    .createTime(now)
                    .updateTime(now)
                    .build();
            authMapper.insertUser(user);
        } else {
            // 4. 老用户：直接用库里的资料
            user = authMapper.selectUserByWxId(wechatUser.getId());
            if (user == null) {
                // wx_id 存在但根表缺行，属数据异常，正常流程到不了这里
                log.error("微信账号存在但用户根表缺行: wechatuserId={}", wechatUser.getId());
                throw new BaseException(CodeEnum.SYSTEM_ERROR);
            }
            //  更新登入时间
            wechatUser.setUpdateTime(LocalDateTime.now());
            userMapper.updateWechatUser(wechatUser);
        }

        // 5. 签发 token 并登记 Redis 会话白名单，channel = MINI
        String token = userTokenService.createToken(user.getId(), ChannelConstant.MINI);

        // 6. 组装用户信息：小程序端 username 恒为 null，nickname/avatar 取 wechatuser；
        //    bound = 已绑定 Web 账号（根表 web_id 非空），已绑定时带上 Web 账号名用于展示
        boolean bound = user.getWebId() != null;
        String boundUsername = null;
        if (bound) {
            WebUser boundWebUser = userMapper.selectWebUserById(user.getWebId());
            boundUsername = boundWebUser == null ? null : boundWebUser.getUsername();
        }
        UserVO userVO = UserVO.builder()
                .id(user.getId())
                .nickname(wechatUser.getNickname())
                .avatar(wechatUser.getAvatar())
                .bound(bound)
                .boundUsername(boundUsername)
                .build();

        return LoginVO.builder()
                .token(token)
                .user(userVO)
                .build();
    }

    /**
     * 退出登录：删除当前 token 的会话，旧 token 立即失效。
     */
    @Override
    public void logout() {
        userTokenService.removeSession(UserContext.getUserId(), UserContext.getTokenId());
    }

}
