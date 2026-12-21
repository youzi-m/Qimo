package com.qimo.infra.bind;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.pojo.vo.BindCodeVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * 账号互通绑定码：6 位数字，存 Redis String，TTL 300 秒。
 * <p>只用一个 key：{@code bind:code:{6位码}} → Web 根 user.id。
 * 每次调用都生成新码；旧码不主动删除，等 300 秒 TTL 自然过期。
 */
@Component
public class BindCodeService {

    /** 绑定码 → Web 根 user.id */
    private static final String CODE_KEY_PREFIX = "bind:code:";

    /** 绑定码有效期 */
    private static final Duration TTL = Duration.ofSeconds(300);

    /** 6 位数字码的取值范围 */
    private static final int CODE_BOUND = 1_000_000;

    /** 碰撞时的最大重试次数 */
    private static final int MAX_ATTEMPTS = 10;

    private static final SecureRandom RANDOM = new SecureRandom();

    /** 一次性消费：值取到就删，避免并发下同一个码被用两次。 */
    private static final DefaultRedisScript<String> CONSUME_SCRIPT = new DefaultRedisScript<>(
            "local value = redis.call('GET', KEYS[1])\n"
                    + "if not value then return nil end\n"
                    + "redis.call('DEL', KEYS[1])\n"
                    + "return value",
            String.class);

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 为 Web 账号生成一个新的绑定码。
     *
     * @param webUserId Web 侧 user 根 id
     * @return 绑定码与有效秒数
     */
    public BindCodeVO createCode(Long webUserId) {
        // SET NX EX 防碰撞覆盖别人的码
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(CODE_BOUND));
            Boolean created = redisTemplate.opsForValue().setIfAbsent(
                    CODE_KEY_PREFIX + code, String.valueOf(webUserId), TTL);
            if (Boolean.TRUE.equals(created)) {
                return BindCodeVO.builder()
                        .bindCode(code)
                        .expireSeconds((int) TTL.toSeconds())
                        .build();
            }
        }
        throw new BaseException(CodeEnum.SYSTEM_ERROR);
    }

    /**
     * 原子取走绑定码：存在才 GET + DEL，返回 webUserId。
     *
     * @throws BaseException 绑定码不存在、已过期或已使用（A0115）
     */
    public Long consume(String code) {
        String value = redisTemplate.execute(CONSUME_SCRIPT, List.of(CODE_KEY_PREFIX + code));
        if (value == null) {
            throw new BaseException(CodeEnum.BIND_CODE_INVALID);
        }
        return Long.valueOf(value);
    }
}
