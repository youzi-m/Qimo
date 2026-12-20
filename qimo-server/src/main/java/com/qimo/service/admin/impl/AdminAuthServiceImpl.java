package com.qimo.service.admin.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.AdminContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.admin.AdminAuthMapper;
import com.qimo.pojo.dto.AdminLoginDTO;
import com.qimo.pojo.entity.AdminUser;
import com.qimo.pojo.vo.AdminLoginVO;
import com.qimo.pojo.vo.AdminVO;
import com.qimo.service.admin.AdminAuthService;
import com.qimo.infra.auth.AdminTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 管理员认证业务实现。
 */
@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AdminAuthMapper adminAuthMapper;

    @Autowired
    private AdminTokenService adminTokenService;

    /**
     * 只查 admin_user，用 BCrypt 比对密码。
     * 账号不存在与密码错误返回同一个 A0121，避免被试探出管理员账号是否存在。
     */
    @Override
    public AdminLoginVO login(AdminLoginDTO loginDTO) {
        AdminUser adminUser = adminAuthMapper.selectByUsername(loginDTO.getUsername());
        if (adminUser == null
                || !passwordEncoder.matches(loginDTO.getPassword(), adminUser.getPasswordHash())) {
            throw new BaseException(CodeEnum.ADMIN_LOGIN_FAILED);
        }

        String token = adminTokenService.createToken(adminUser.getId());
        AdminVO admin = AdminVO.builder()
                .id(adminUser.getId())
                .username(adminUser.getUsername())
                .build();
        return AdminLoginVO.builder()
                .token(token)
                .admin(admin)
                .build();
    }

    @Override
    public void logout() {
        adminTokenService.removeSession(AdminContext.getAdminId(), AdminContext.getTokenId());
    }
}
