package com.qimo.service.impl;

import com.qimo.common.context.UserContext;
import com.qimo.mapper.UserMapper;
import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.support.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    private PasswordEncoder passwordEncoder;
    private UserMapper userMapper;
    private TokenService tokenService;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = mock(PasswordEncoder.class);
        userMapper = mock(UserMapper.class);
        tokenService = mock(TokenService.class);

        userService = new UserServiceImpl();
        ReflectionTestUtils.setField(userService, "passwordEncoder", passwordEncoder);
        ReflectionTestUtils.setField(userService, "userMapper", userMapper);
        ReflectionTestUtils.setField(userService, "tokenService", tokenService);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void changePasswordRevokesOtherSessions() {
        UserContext.set(5L, "WEB", "jti-current");
        User root = User.builder().id(5L).webId(10L).build();
        WebUser webUser = WebUser.builder().id(10L).passwordHash("old-hash").build();
        when(userMapper.selectById(5L)).thenReturn(root);
        when(userMapper.selectWebUserById(10L)).thenReturn(webUser);
        when(passwordEncoder.matches("oldPass123", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("newPass123")).thenReturn("new-hash");

        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword("oldPass123");
        dto.setNewPassword("newPass123");

        userService.changePassword(dto);

        assertEquals("new-hash", webUser.getPasswordHash());
        verify(userMapper).updateWebUser(webUser);
        verify(tokenService).revokeOtherSessions(5L, "jti-current");
    }
}
