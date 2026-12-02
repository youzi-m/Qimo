package com.qimo.common.exception;

import com.qimo.common.constant.CodeEnum;

/**
 * 业务异常。
 * 全项目只有这一个异常类，用 CodeEnum 区分具体错误，不再给每种错误建一个子类。
 */
public class BaseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 错误类型，code 和默认文案都从它取 */
    private final CodeEnum errorCode;

    /** 自定义文案，为 null 时用枚举里的默认值 */
    private final String message;

    /** 附加数据，如 {"field": "username"}，一般只有参数校验用得上 */
    private final Object data;

    /** 最常用：错误类型定了，码和文案都定了 */
    public BaseException(CodeEnum errorCode) {
        this(errorCode, null, null);
    }

    /** 需要更具体的提示时用，比如 NOT_FOUND 配「题库不存在」 */
    public BaseException(CodeEnum errorCode, String message) {
        this(errorCode, message, null);
    }

    /** 需要带附加数据时用，比如告诉前端是哪个字段错了 */
    public BaseException(CodeEnum errorCode, String message, Object data) {
        super(message);
        this.errorCode = errorCode;
        this.message = message;
        this.data = data;
    }

    /** 业务码，如 "A0101"，由枚举决定，不单独存一份 */
    public String getCode() {
        return errorCode.getCode();
    }

    @Override
    public String getMessage() {
        return message != null ? message : errorCode.getMessage();
    }

    public CodeEnum getErrorCode() {
        return errorCode;
    }

    public Object getData() {
        return data;
    }
}