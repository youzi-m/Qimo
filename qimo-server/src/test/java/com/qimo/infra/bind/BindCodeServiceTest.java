package com.qimo.infra.bind;

import com.qimo.pojo.vo.BindCodeVO;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BindCodeServiceTest {

    private final FakeRedisTemplate redis = new FakeRedisTemplate();

    private final BindCodeService bindCodeService = new BindCodeService();

    BindCodeServiceTest() {
        ReflectionTestUtils.setField(bindCodeService, "redisTemplate", redis);
    }

    @Test
    void createCode_storesSixDigitCodeWith300Seconds() {
        BindCodeVO result = bindCodeService.createCode(7L);

        assertTrue(result.getBindCode().matches("\\d{6}"));
        assertEquals(300, result.getExpireSeconds().intValue());
        assertEquals("7", redis.store.get("bind:code:" + result.getBindCode()));
        assertEquals(300L, redis.ttlSeconds.get("bind:code:" + result.getBindCode()));
    }

    @Test
    void createCode_alwaysCreatesNewCode() {
        BindCodeVO first = bindCodeService.createCode(7L);
        BindCodeVO second = bindCodeService.createCode(7L);

        assertNotEquals(first.getBindCode(), second.getBindCode());
        assertEquals(2, redis.store.size());
        assertEquals("7", redis.store.get("bind:code:" + first.getBindCode()));
        assertEquals("7", redis.store.get("bind:code:" + second.getBindCode()));
        assertEquals(300, second.getExpireSeconds().intValue());
    }

    /**
     * 用内存 Map 模拟 StringRedisTemplate 的 String 操作；不依赖真实 Redis 与 Mockito。
     */
    private static final class FakeRedisTemplate extends StringRedisTemplate {

        private final Map<String, String> store = new HashMap<>();

        private final Map<String, Long> ttlSeconds = new HashMap<>();

        private final ValueOperations<String, String> valueOps = (ValueOperations<String, String>)
                Proxy.newProxyInstance(FakeRedisTemplate.class.getClassLoader(),
                        new Class<?>[]{ValueOperations.class},
                        (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "get":
                                    return store.get(args[0]);
                                case "setIfAbsent": {
                                    String key = (String) args[0];
                                    if (store.containsKey(key)) {
                                        return Boolean.FALSE;
                                    }
                                    store.put(key, (String) args[1]);
                                    ttlSeconds.put(key, ((Duration) args[2]).getSeconds());
                                    return Boolean.TRUE;
                                }
                                default:
                                    throw new UnsupportedOperationException(method.getName());
                            }
                        });

        @Override
        public ValueOperations<String, String> opsForValue() {
            return valueOps;
        }

        @Override
        public Long getExpire(String key, TimeUnit timeUnit) {
            return ttlSeconds.get(key);
        }
    }
}
