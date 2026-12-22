package com.qimo.service.user.impl;

import com.qimo.mapper.user.AccountBindMapper;
import com.qimo.mapper.user.UserMapper;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 账号合并后只保留最新一局进行中会话（BR-SESSION-01）。
 */
class AccountBindMergeSessionTest {

    private static final Long WEB_ROOT = 1L;
    private static final Long WX_ROOT = 2L;

    private final List<String> calls = new ArrayList<>();
    private Object[] finishArgs;

    private void merge(Long latestSessionId) {
        AccountBindMapper bindMapper = (AccountBindMapper) Proxy.newProxyInstance(
                AccountBindMapper.class.getClassLoader(), new Class<?>[]{AccountBindMapper.class},
                (proxy, method, args) -> {
                    calls.add(method.getName());
                    return switch (method.getName()) {
                        case "lockUsers" -> List.of(
                                User.builder().id(WEB_ROOT).webId(10L).build(),
                                User.builder().id(WX_ROOT).wxId(20L).build());
                        case "lockLatestOngoingSessionId" -> {
                            assertEquals(WEB_ROOT, args[0]);
                            yield latestSessionId;
                        }
                        case "finishOtherOngoingSessions" -> {
                            finishArgs = args;
                            yield 1;
                        }
                        case "countResidual" -> 0;
                        default -> 1;
                    };
                });
        UserMapper userMapper = (UserMapper) Proxy.newProxyInstance(
                UserMapper.class.getClassLoader(), new Class<?>[]{UserMapper.class},
                (proxy, method, args) -> WebUser.builder().id(10L).username("zhangsan").build());

        AccountBindServiceImpl service = new AccountBindServiceImpl();
        ReflectionTestUtils.setField(service, "accountBindMapper", bindMapper);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.invokeMethod(service, "merge", WEB_ROOT, WX_ROOT);
    }

    @Test
    void keepsLatestSessionAfterMove() {
        merge(99L);
        assertEquals(WEB_ROOT, finishArgs[0]);
        assertEquals(99L, finishArgs[1]);
        // 必须先迁移再挑最新，否则看不到小程序那一局
        assertTrue(calls.indexOf("moveQuizSessions") < calls.indexOf("lockLatestOngoingSessionId"));
        assertTrue(calls.contains("insertMergeLog"));
    }

    @Test
    void noOngoingSession_finishesNothing() {
        merge(null);
        assertFalse(calls.contains("finishOtherOngoingSessions"));
        assertTrue(calls.contains("insertMergeLog"));
    }
}
