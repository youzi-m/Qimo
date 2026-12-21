package com.qimo.common.constant;

import lombok.Getter;

/**
 * 业务错误码。
 * 每个 code 对应唯一的 message，是全项目错误提示的唯一来源。
 * 加错误只改这个文件，不用再去别处同步文案。
 * 编号分段：A01xx 认证 / A02xx 资源 / A03xx 权限 / A04xx 参数 / A05xx 系统。
 */
@Getter
public enum CodeEnum {

    // ==================== 成功 ====================
    SUCCESS("0", "ok"),

    // ==================== A01xx 认证与账号 ====================
    /** 用户不存在与密码错误共用，避免被试探出哪些账号存在 */
    LOGIN_FAILED("A0101", "账号或密码错误"),
    /** 微信登录失败：code 无效/已使用/微信接口异常（同 A0101，文案区别于账号密码登录） */
    WECHAT_LOGIN_FAILED("A0101", "微信登录失败，请重试"),
    /** 未登录，由拦截器返回 HTTP 401 */
    UNAUTHORIZED("A0102", "请先登录"),
    USERNAME_INVALID("A0103", "用户名需 2–20 位，仅支持中文、字母、数字、下划线"),
    PASSWORD_INVALID("A0104", "密码长度需为 6–32 位"),
    USERNAME_EXISTS("A0105", "该用户名已被注册"),
    /** V1.5 邮箱验证码 */
    EMAIL_CODE_ERROR("A0106", "验证码错误"),
    EMAIL_CODE_TOO_FREQUENT("A0107", "验证码发送过于频繁，请稍后再试"),
    PASSWORD_NOT_SET("A0108", "该账号未设置密码"),
    PASSWORD_SAME("A0109", "新密码不能与原密码相同"),
    OLD_PASSWORD_WRONG("A0110", "原密码错误"),
    /** 注册 / 发送注册验证码时邮箱已被其他账号使用 */
    EMAIL_EXISTS("A0111", "该邮箱已被注册"),
    AVATAR_INVALID("A0112", "头像编号不存在"),
    /** 邮件服务发送注册验证码失败 */
    EMAIL_SEND_FAILED("A0113", "验证码发送失败，请稍后重试"),
    /** 生成绑定码时当前 Web 账号已绑定微信 */
    BIND_ALREADY_BOUND("A0114", "你已绑定微信"),
    /** 提交绑定码时绑定码不存在、已过期或已使用 */
    BIND_CODE_INVALID("A0115", "绑定码无效或已过期"),
    /** 提交绑定码时当前小程序账号已绑定过 Web 账号 */
    WECHAT_ALREADY_BOUND("A0116", "该微信已绑定其他账号"),
    /** 提交绑定码时目标 Web 账号已绑定其他微信 */
    BIND_TARGET_ALREADY_BOUND("A0117", "目标账号已绑定其他微信"),
    /** 修改邮箱时新邮箱与当前邮箱相同 */
    EMAIL_SAME("A0118", "新邮箱不能与当前邮箱相同"),
    /** 管理员账号不存在与密码错误共用，避免被试探出哪些管理员账号存在 */
    ADMIN_LOGIN_FAILED("A0121", "管理员账号或密码错误"),

    // ==================== A02xx 资源状态 ====================
    NOT_FOUND("A0201", "资源不存在"),
    STATUS_NOT_ALLOWED("A0202", "状态不允许"),
    LIBRARY_NOT_FOUND("A0203", "题库不存在"),
    QUESTION_NOT_FOUND("A0204", "题目不存在"),
    TASK_NOT_FOUND("A0205", "任务不存在"),
    SESSION_NOT_FOUND("A0206", "会话不存在"),
    SESSION_FINISHED("A0207", "该会话已结束，无法作答"),
    LIBRARY_EMPTY("A0208", "该题库没有可作答的题目"),
    NO_WRONG_QUESTION("A0209", "当前没有错题可重做"),
    QUESTION_IN_SESSION("A0210", "该题正在刷题中，请先结束本次刷题"),

    // ==================== A03xx 权限 ====================
    FORBIDDEN("A0303", "无权访问该资源"),
    /** 非管理员身份访问管理端，由管理端拦截器返回 HTTP 403 */
    ADMIN_REQUIRED("A0304", "需要管理员权限"),

    // ==================== A04xx 参数 ====================
    /** 通用参数错误，带 data.field 时指出具体字段 */
    PARAM_INVALID("A0400", "参数非法"),
    /** 小程序昵称不合规 */
    NICKNAME_INVALID("A0400", "昵称长度需为 1–16 字"),
    /** 头像文件为空 */
    AVATAR_FILE_EMPTY("A0400", "文件为空"),
    /** 头像超过 2MB */
    AVATAR_FILE_TOO_LARGE("A0400", "文件过大，最大 2MB"),
    /** 头像格式不符 */
    AVATAR_TYPE_INVALID("A0400", "仅支持 jpg/png 格式"),

    LIMIT_EXCEEDED("A0401", "操作过于频繁，请稍后再试"),
    ORDER_MODE_INVALID("A0402", "出题顺序取值非法"),
    SCOPE_INVALID("A0403", "重做范围取值非法"),
    ANSWER_FORMAT_INVALID("A0404", "答案格式非法"),
    ANSWER_SAME("A0405", "答案与当前值相同"),
    POSITION_OUT_OF_RANGE("A0406", "题号超出范围"),
    QUESTION_NOT_IN_SESSION("A0407", "题目不属于本次会话"),
    FILE_TYPE_INVALID("A0408", "仅支持 .docx 格式的文件"),
    QUESTION_TYPE_UNSUPPORTED("A0409", "暂不支持该题型"),
    FILE_TOO_LARGE("A0410", "文件大小不能超过 10MB"),
    LIBRARY_LIMIT("A0411", "题库数量已达上限"),
    TASK_BUSY("A0412", "已有任务正在解析，请稍后再试"),
    /** 文档损坏或无法识别，没解析出任何有效题目 */
    PARSE_FAILED("A0413", "文档解析失败，请检查文件后重新上传"),
    /** 单个题库题目数超过上限 */
    QUESTION_LIMIT_EXCEEDED("A0414", "题目数不能超过 1000 道，请拆分后重新上传"),

    // ==================== A05xx 系统 ====================
    SYSTEM_ERROR("A0500", "服务器开小差了，请稍后再试"),
    /** 服务重启导致任务中断，由启动补偿写入 */
    SERVER_RESTART("A0501", "服务重启导致任务中断，请重新上传"),
    /** 数据状态异常，如会话缺少题目、题库已删但记录残留 */
    DATA_INCONSISTENT("A0502", "数据状态异常，请重新开始刷题"),
    QUEUE_FULL("A0503", "当前任务较多，请稍后再试");

    /** 错误码，前端靠它判断分支，不依赖文案 */
    private final String code;

    /** 提示语，前端直接展示 */
    private final String message;

    CodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
