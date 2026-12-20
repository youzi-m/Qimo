package com.qimo.handler;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import org.springframework.dao.DuplicateKeyException;
import com.qimo.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * 全局异常处理。
 * 业务代码只管 throw，这里统一转成 Result 返回。
 * 未登录不在这里处理，401 由拦截器直接写响应。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：密码错、资源不存在这类预期内的失败，记 warn 就够 */
    @ExceptionHandler(BaseException.class)
    public Result<Object> handleBusiness(BaseException ex) {
        log.warn("业务异常: code={}, message={}", ex.getCode(), ex.getMessage());
        return Result.error(ex.getCode(), ex.getMessage(), ex.getData());
    }

    /** 参数校验失败：@Valid 没通过，返回 A0400 并带上哪个字段错了 */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Object> handleInvalid(Exception ex) {
        FieldError fieldError = ex instanceof MethodArgumentNotValidException m
                ? m.getBindingResult().getFieldError()
                : ((BindException) ex).getBindingResult().getFieldError();

        if (fieldError == null) {
            return Result.error(CodeEnum.PARAM_INVALID.getCode(),
                    CodeEnum.PARAM_INVALID.getMessage());
        }

        return Result.error(
                CodeEnum.PARAM_INVALID.getCode(),
                fieldError.getDefaultMessage(),
                Map.of("field", fieldError.getField()));
    }

    /** 唯一索引冲突：并发注册时用户名 / 邮箱冲突由数据库兜底抛出，按索引名转成对应提示 */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Object> handleDuplicateKey(DuplicateKeyException ex) {
        log.warn("唯一键冲突: {}", ex.getMessage());
        String detail = ex.getMostSpecificCause().getMessage();
        if (detail != null && detail.contains("uk_email")) {
            return Result.error(CodeEnum.EMAIL_EXISTS.getCode(), CodeEnum.EMAIL_EXISTS.getMessage());
        }
        return Result.error(CodeEnum.USERNAME_EXISTS.getCode(),
                CodeEnum.USERNAME_EXISTS.getMessage());
    }

    /** 文档超出上传限制时，Spring 可能在进入 Controller 前拒绝请求。 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Object> handleMaxUploadSize(MaxUploadSizeExceededException ex,
                                               HttpServletRequest request) {
        String uploadPath = request.getContextPath() + "/upload";
        if ("POST".equals(request.getMethod()) && uploadPath.equals(request.getRequestURI())) {
            return Result.error(CodeEnum.FILE_TOO_LARGE.getCode(), CodeEnum.FILE_TOO_LARGE.getMessage());
        }
        return handleOther(ex);
    }

    /** 兜底：其余所有异常。堆栈只进日志，对外统一 A0500，不暴露内部细节 */
    @ExceptionHandler(Exception.class)
    public Result<Object> handleOther(Exception ex) {
        log.error("系统异常", ex);
        return Result.error(CodeEnum.SYSTEM_ERROR.getCode(),
                CodeEnum.SYSTEM_ERROR.getMessage());
    }
}
