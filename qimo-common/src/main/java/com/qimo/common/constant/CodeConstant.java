package com.qimo.common.constant;

/**
 * 业务错误码。
 * <p>分段规则见《02-架构设计》5.2 与《04-接口设计》1.4。
 */
public final class CodeConstant {

    private CodeConstant() {
    }

    /** 成功 */
    public static final String SUCCESS = "0";

    // ---------------- A01xx 认证与账号 ----------------

    /** 登录失败（用户不存在或密码错误，不区分） */
    public static final String LOGIN_FAILED = "A0101";
    /** 未登录 / 登录失效（HTTP 401） */
    public static final String UNAUTHORIZED = "A0102";
    /** 用户名已被注册 */
    public static final String USERNAME_EXISTS = "A0105";
    /** 验证码错误（V1.5） */
    public static final String EMAIL_CODE_ERROR = "A0106";
    /** 验证码发送过频（V1.5） */
    public static final String EMAIL_CODE_TOO_FREQUENT = "A0107";

    // ---------------- A02xx 资源状态 ----------------

    /** 资源不存在 */
    public static final String NOT_FOUND = "A0201";
    /** 状态不允许（重复操作 / 会话已结束等） */
    public static final String STATUS_NOT_ALLOWED = "A0202";

    // ---------------- A03xx 权限 ----------------

    /** 越权访问 */
    public static final String FORBIDDEN = "A0303";

    // ---------------- A04xx 参数 ----------------

    /** 参数非法，data.field 指出错字段 */
    public static final String PARAM_INVALID = "A0400";
    /** 频率或容量超限 */
    public static final String LIMIT_EXCEEDED = "A0401";

    // ---------------- A05xx 系统 ----------------

    /** 内部错误 */
    public static final String SYSTEM_ERROR = "A0500";
    /** 任务队列已满 */
    public static final String QUEUE_FULL = "A0503";
}
