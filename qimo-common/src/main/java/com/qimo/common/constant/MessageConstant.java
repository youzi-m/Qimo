package com.qimo.common.constant;

/**
 * 面向用户的提示语。
 * <p>取值与《04-接口设计》各接口的 message 列保持一致，前端按此展示。
 */
public final class MessageConstant {

    private MessageConstant() {
    }

    public static final String OK = "ok";

    // 认证
    public static final String LOGIN_FAILED = "账号或密码错误";
    public static final String UNAUTHORIZED = "请先登录";
    public static final String USERNAME_EXISTS = "该用户名已被注册";
    public static final String USERNAME_INVALID = "用户名需 3–20 位，不能包含空格或特殊符号";
    public static final String PASSWORD_INVALID = "密码长度需为 6–32 位";
    public static final String PASSWORD_NOT_SET = "该账号未设置密码";
    public static final String PASSWORD_SAME = "新密码不能与原密码相同";
    public static final String OLD_PASSWORD_WRONG = "原密码错误";
    public static final String TOO_FREQUENT = "操作过于频繁，请稍后再试";

    // 资源
    public static final String LIBRARY_NOT_FOUND = "题库不存在";
    public static final String QUESTION_NOT_FOUND = "题目不存在";
    public static final String TASK_NOT_FOUND = "任务不存在";
    public static final String SESSION_NOT_FOUND = "会话不存在";
    public static final String SESSION_FINISHED = "该会话已结束，无法作答";
    public static final String QUESTION_IN_SESSION = "该题正在刷题中，请先结束本次刷题";
    public static final String LIBRARY_EMPTY = "该题库没有可作答的题目";
    public static final String NO_WRONG_QUESTION = "当前没有错题可重做";

    // 权限
    public static final String FORBIDDEN = "无权访问该资源";

    // 参数
    public static final String PARAM_INVALID = "参数非法";
    public static final String ORDER_MODE_INVALID = "出题顺序取值非法";
    public static final String SCOPE_INVALID = "重做范围取值非法";
    public static final String ANSWER_FORMAT_INVALID = "答案格式非法";
    public static final String ANSWER_SAME = "答案与当前值相同";
    public static final String POSITION_OUT_OF_RANGE = "题号超出范围";
    public static final String QUESTION_NOT_IN_SESSION = "题目不属于本次会话";

    // 上传
    public static final String FILE_TYPE_INVALID = "仅支持 .docx 格式的文件";
    public static final String QUESTION_TYPE_UNSUPPORTED = "暂不支持该题型";
    public static final String FILE_TOO_LARGE = "文件大小不能超过 10MB";
    public static final String LIBRARY_LIMIT = "题库数量已达上限";
    public static final String TASK_BUSY = "已有任务正在解析，请稍后再试";
    public static final String QUEUE_FULL = "当前任务较多，请稍后再试";

    // 系统
    public static final String SYSTEM_ERROR = "服务器开小差了，请稍后再试";
}
