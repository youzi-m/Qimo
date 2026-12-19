package com.qimo.common.context;

/**
 * 当前登录管理员上下文（ThreadLocal）。
 * 与用户上下文分开存放，避免两套身份 id 串用。
 */
public final class AdminContext {

    /** 当前管理员 id，对应 admin_user.id */
    private static final ThreadLocal<Long> CURRENT_ADMIN_ID = new ThreadLocal<>();

    /** 当前管理员会话 jti，后续退出登录时使用 */
    private static final ThreadLocal<String> CURRENT_TOKEN_ID = new ThreadLocal<>();

    private AdminContext() {
    }

    public static void set(Long adminId, String tokenId) {
        CURRENT_ADMIN_ID.set(adminId);
        CURRENT_TOKEN_ID.set(tokenId);
    }

    public static Long getAdminId() {
        return CURRENT_ADMIN_ID.get();
    }

    public static String getTokenId() {
        return CURRENT_TOKEN_ID.get();
    }

    public static void clear() {
        CURRENT_ADMIN_ID.remove();
        CURRENT_TOKEN_ID.remove();
    }
}
