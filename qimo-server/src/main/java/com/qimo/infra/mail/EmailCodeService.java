package com.qimo.infra.mail;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.common.properties.EmailCodeProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 邮箱验证码：生成、Redis 存储、一次性校验、重发冷却与单邮箱每日上限。
 * <p>验证码 6 位数字、5 分钟过期；校验成功后立即删除（一次性）。
 * 按已确认口径不设输错次数上限，只靠过期作废；防暴力尝试由发码 / 提交接口的 IP 限流承担。
 * <p>按场景分 key：注册 {@code register}、修改邮箱 {@code change}，两个场景的验证码互不通用。
 */
@Slf4j
@Component
public class EmailCodeService {

    private static final String CODE_KEY_PREFIX = "auth:email:code:";
    private static final String COOLDOWN_KEY_PREFIX = "auth:email:cooldown:";
    private static final String DAILY_KEY_PREFIX = "auth:email:daily:";
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 注册邮箱验证码场景 */
    public static final String SCENE_REGISTER = "register";
    /** 修改邮箱验证码场景 */
    public static final String SCENE_CHANGE = "change";

    /** 常规 ASCII 邮箱格式；长度另限 128（webuser.email 列宽） */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$");
    private static final int EMAIL_MAX_LENGTH = 128;

    /** 固定窗口计数：INCR 后首次设置过期时间，返回当前窗口内的计数 */
    private static final DefaultRedisScript<Long> INCR_WITH_EXPIRE = new DefaultRedisScript<>(
            "local current = redis.call('INCR', KEYS[1])\n"
                    + "if current == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end\n"
                    + "return current",
            Long.class);

    /** 一次性消费：值相等才删除，避免并发下同一验证码被用两次 */
    private static final DefaultRedisScript<Long> VERIFY_AND_DELETE = new DefaultRedisScript<>(
            "local current = redis.call('GET', KEYS[1])\n"
                    + "if current == ARGV[1] then redis.call('DEL', KEYS[1]) return 1 end\n"
                    + "return 0",
            Long.class);

    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private EmailCodeProperties properties;

    @Autowired
    private EmailSender emailSender;

    /**
     * 规范化邮箱并校验格式；不合法时抛 A0400（data.field=email）。
     */
    public static String normalizeEmail(String raw) {
        String email = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (email.length() > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BaseException(CodeEnum.PARAM_INVALID, "请输入正确的邮箱地址",
                    Map.of("field", "email"));
        }
        return email;
    }

    /**
     * 发送注册验证码：先占用重发冷却，再检查单邮箱每日次数，最后生成、存储并发送。
     */
    public void sendRegisterCode(String email) {
        sendCode(SCENE_REGISTER, email);
    }

    /**
     * 发送修改邮箱验证码（发到新邮箱）。冷却、每日上限与注册场景各自独立。
     */
    public void sendChangeCode(String email) {
        sendCode(SCENE_CHANGE, email);
    }

    private void sendCode(String scene, String email) {
        //拼接key
        String codeKey = CODE_KEY_PREFIX + scene + ":" + email;
        String cooldownKey = COOLDOWN_KEY_PREFIX + scene + ":" + email;

        // 1. 同一邮箱 60 秒内只能发一次（SET NX EX，原子）
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(cooldownKey, "1",
                Duration.ofSeconds(properties.getResendIntervalSeconds()));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BaseException(CodeEnum.EMAIL_CODE_TOO_FREQUENT);
        }

        // 2. 单邮箱每日上限（key 带日期，24 小时后自动过期）
        String dailyKey = DAILY_KEY_PREFIX + scene + ":" + email + ":" + LocalDate.now(ZONE);
        Long dailyCount = redisTemplate.execute(INCR_WITH_EXPIRE, List.of(dailyKey),
                String.valueOf(Duration.ofDays(1).toSeconds()));
        if (dailyCount == null) {
            throw new IllegalStateException("验证码每日计数失败");
        }
        if (dailyCount > properties.getDailyLimitPerEmail()) {
            throw new BaseException(CodeEnum.EMAIL_CODE_TOO_FREQUENT);
        }

        // 3. 生成 6 位数字并写入 Redis（5 分钟 TTL），再发邮件；发送失败清理验证码与冷却
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        redisTemplate.opsForValue().set(codeKey, code,
                Duration.ofSeconds(properties.getTtlSeconds()));
        try {
            emailSender.sendCode(scene, email, code, properties.getTtlSeconds());
        } catch (RuntimeException ex) {
            log.warn("验证码邮件发送失败，清理验证码与冷却: {}", ex.getMessage());
            redisTemplate.delete(codeKey);
            redisTemplate.delete(cooldownKey);
            throw new BaseException(CodeEnum.EMAIL_SEND_FAILED);
        }
    }

    /**
     * 校验并消费注册验证码。错误、过期、已用过统一返回 A0106；不累加输错次数。
     */
    public void verifyRegisterCode(String email, String code) {
        verifyCode(SCENE_REGISTER, email, code);
    }

    /**
     * 校验并消费修改邮箱验证码。
     */
    public void verifyChangeCode(String email, String code) {
        verifyCode(SCENE_CHANGE, email, code);
    }

    private void verifyCode(String scene, String email, String code) {
        Long result = redisTemplate.execute(VERIFY_AND_DELETE,
                List.of(CODE_KEY_PREFIX + scene + ":" + email), code);
        if (result == null || result != 1L) {
            throw new BaseException(CodeEnum.EMAIL_CODE_ERROR);
        }
    }

}
