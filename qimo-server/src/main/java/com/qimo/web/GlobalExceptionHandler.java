package com.qimo.web;

import com.qimo.common.exception.BusinessException;
import com.qimo.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理（《02-架构设计》5.3）。
 * <p>约定：业务异常原样返回错误码；参数校验失败返回 A0400 + 具体字段名；
 * 未知异常返回 A0500 + traceId，堆栈只写日志不返回前端。
 * <p>业务失败一律 HTTP 200 + code != 0，仅鉴权失败用 401。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 业务异常：原样返回错误码。
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Object> handleBusinessException(BusinessException e) {
        // TODO 回填 traceId，并把 e.getData() 放进 data
        return Result.error(e.getCode(), e.getMessage(), e.getData());
    }

    // TODO 参数校验异常（MethodArgumentNotValidException / ConstraintViolationException）→ A0400 + data.field
    // TODO 鉴权异常 → HTTP 401 + A0102
    // TODO 兜底 Exception → A0500 + traceId，堆栈只写日志
}
