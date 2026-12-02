package com.qimo.service.impl;

import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.common.properties.JwtProperties;
import com.qimo.common.util.JwtUtil;
import com.qimo.mapper.AuthMapper;
import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.vo.LoginVO;
import com.qimo.pojo.vo.UserVO;
import com.qimo.service.AuthService;
import com.qimo.support.AvatarUrlBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 账号密码登录。
 */
@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthMapper authMapper;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private AvatarUrlBuilder avatarUrlBuilder;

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

        // 4. 签发 token
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("channel", ChannelConstant.WEB);
        String token = JwtUtil.createJwt(jwtProperties.getSecret(), jwtProperties.getTtl(), claims);

        // 5. 组装用户信息
        UserVO userVO = UserVO.builder()
                .id(user.getId())
                .username(webUser.getUsername())
                .nickname(null)
                .avatar(avatarUrlBuilder.toUrl(webUser.getAvatar())) // 拼成完整 URL
                .build();

        return LoginVO.builder().token(token).user(userVO).build();
    }
}
