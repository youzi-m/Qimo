package com.qimo.common.context;

/**
 * 当前登录用户上下文（ThreadLocal）。
 * <p>由 AuthInterceptor 写入、在 finally 中清理；Service 层通过它取当前用户 id，
 * 不信任任何前端传参（NFR-SEC-02）。
 */
public final class UserContext {

    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    private UserContext() {
    }

    public static void setUserId(Long userId) {
        CURRENT_USER_ID.set(userId);
    }

    public static Long getUserId() {
        return CURRENT_USER_ID.get();
    }

    public static void clear() {
        CURRENT_USER_ID.remove();
    }
}
