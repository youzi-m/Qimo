package com.qimo.common.context;

/**
 * 当前登录用户上下文（ThreadLocal）。
 * 拦截器验签后写入，请求结束在 afterCompletion 里清理。
 * Service 层通过它取当前用户，不信任前端传参（NFR-SEC-02）。
 */
public final class UserContext {

    /** 当前用户 id，对应 user 根表的 id */
    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    /** 登录来源，取值 WEB / MINI，对应 JWT 载荷里的 channel */
    private static final ThreadLocal<String> CURRENT_CHANNEL = new ThreadLocal<>();

    private UserContext() {
    }

    /** 一次写入用户 id 和来源，拦截器用这个 */
    public static void set(Long userId, String channel) {
        CURRENT_USER_ID.set(userId);
        CURRENT_CHANNEL.set(channel);
    }

    public static void setUserId(Long userId) {
        CURRENT_USER_ID.set(userId);
    }

    public static Long getUserId() {
        return CURRENT_USER_ID.get();
    }

    /** 登录来源：WEB 或 MINI。旧 token 没有 channel 时为 null */
    public static String getChannel() {
        return CURRENT_CHANNEL.get();
    }

    public static void clear() {
        // 两个都要清，线程复用时不清理会让下一个请求读到上一个用户的身份
        CURRENT_USER_ID.remove();
        CURRENT_CHANNEL.remove();
    }
}
