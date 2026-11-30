package com.qimo.common.exception;

import lombok.Getter;

/**
 * 业务异常基类。
 * <p>由 GlobalExceptionHandler 捕获后原样返回 {@code code}，HTTP 状态码仍为 200。
 */
@Getter
public class BaseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码，见 CodeConstant */
    private final String code;

    public BaseException(String code, String message) {
        super(message);
        this.code = code;
    }

    public BaseException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }
}
