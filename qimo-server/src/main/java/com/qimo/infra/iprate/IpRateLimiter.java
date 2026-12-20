package com.qimo.infra.iprate;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.common.properties.RateLimitProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 按「场景 + IP」做固定窗口限流：同一 IP 对同一场景在窗口内请求超过阈值就抛 A0401。
 * <p>计数存在 Redis：{@code qimo:rate:{scene}:{ip}}，首次请求时设置窗口过期时间，
 * 之后窗口过期自动消失。INCR 和 EXPIRE 用 Lua 脚本一起执行，避免并发下的过期遗漏。
 * Redis 连接异常不吞掉，交给全局异常处理（A0500）。
 */
@Component
public class IpRateLimiter {

    /** 场景 key 前缀；场景名由拦截器固定传入，不拼接用户输入。 */
    private static final String KEY_PREFIX = "qimo:rate:";

    /** INCR 后第一次设置过期时间，返回当前窗口内的计数。 */
    private static final DefaultRedisScript<Long> INCR_WITH_EXPIRE = new DefaultRedisScript<>(
            "local current = redis.call('INCR', KEYS[1])\n"
                    + "if current == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end\n"
                    + "return current",
            Long.class);

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 计数并判断是否超限。
     *
     * @param scene  场景名（login / register / admin-login）
     * @param ip     可信客户端 IP（由代理转发头解析后的 remoteAddr）
     * @param bucket 当前场景的阈值与窗口
     */
    public void check(String scene, String ip, RateLimitProperties.Bucket bucket) {
        String key = KEY_PREFIX + scene + ":" + ip;
        Long count = redisTemplate.execute(INCR_WITH_EXPIRE, List.of(key),
                String.valueOf(bucket.getWindowSeconds()));
        if (count == null) {
            throw new IllegalStateException("限流计数失败");
        }
        if (count > bucket.getLimit()) {
            throw new BaseException(CodeEnum.LIMIT_EXCEEDED);
        }
    }
}
