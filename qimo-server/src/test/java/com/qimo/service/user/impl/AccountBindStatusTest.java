package com.qimo.service.user.impl;

import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.user.UserMapper;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.vo.BindStatusVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 账号互通绑定状态（GET /users/bind-status）：两端口径一致，boundUsername 只给小程序。
 */
class AccountBindStatusTest {

    private final Map<Long, User> users = new HashMap<>();
    private final Map<Long, WebUser> webUsers = new HashMap<>();
    private final AccountBindServiceImpl service = new AccountBindServiceImpl();

    AccountBindStatusTest() {
        UserMapper mapper = (UserMapper) Proxy.newProxyInstance(
                UserMapper.class.getClassLoader(), new Class<?>[]{UserMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectById" -> users.get((Long) args[0]);
                    case "selectWebUserById" -> webUsers.get((Long) args[0]);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        ReflectionTestUtils.setField(service, "userMapper", mapper);
        // 已绑定：根 1 同时挂 web 10 / wx 20
        users.put(1L, User.builder().id(1L).webId(10L).wxId(20L).build());
        // 只有 Web
        users.put(2L, User.builder().id(2L).webId(11L).build());
        // 只有微信
        users.put(3L, User.builder().id(3L).wxId(21L).build());
        webUsers.put(10L, WebUser.builder().id(10L).username("zhangsan").build());
        webUsers.put(11L, WebUser.builder().id(11L).username("lisi").build());
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void web_bound_returnsTrueWithoutUsername() {
        UserContext.set(1L, ChannelConstant.WEB, "t");
        BindStatusVO vo = service.bindStatus();
        assertTrue(vo.getBound());
        assertNull(vo.getBoundUsername());
    }

    @Test
    void web_unbound_returnsFalse() {
        UserContext.set(2L, ChannelConstant.WEB, "t");
        assertFalse(service.bindStatus().getBound());
    }

    @Test
    void mini_bound_returnsWebUsername() {
        UserContext.set(1L, ChannelConstant.MINI, "t");
        BindStatusVO vo = service.bindStatus();
        assertTrue(vo.getBound());
        assertEquals("zhangsan", vo.getBoundUsername());
    }

    @Test
    void mini_unbound_returnsFalseWithoutUsername() {
        UserContext.set(3L, ChannelConstant.MINI, "t");
        BindStatusVO vo = service.bindStatus();
        assertFalse(vo.getBound());
        assertNull(vo.getBoundUsername());
    }

    @Test
    void missingRoot_isForbidden() {
        // 合并后仍拿着已删除根的旧 token
        UserContext.set(99L, ChannelConstant.MINI, "t");
        assertThrows(BaseException.class, service::bindStatus);
    }
}
