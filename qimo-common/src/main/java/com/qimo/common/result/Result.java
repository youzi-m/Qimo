package com.qimo.common.result;

import com.qimo.common.constant.TraceConstant;
import com.qimo.common.constant.CodeEnum;
import lombok.Data;
import org.slf4j.MDC;

import java.io.Serializable;

/**
 * 统一响应结构：code / message / data / traceId。
 * 业务失败也返回 HTTP 200，只有未登录返回 401。
 */
@Data
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** "0" 表示成功，其余见 CodeEnum */
    private String code;

    /** 提示语，成功时为 "ok" */
    private String message;

    /** 业务数据，没有就为 null */
    private T data;

    /** 链路标识，从 MDC 自动取，不用手动设 */
    private String traceId;

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(CodeEnum.SUCCESS.getCode());
        result.setMessage(CodeEnum.SUCCESS.getMessage());
        result.setData(data);
        result.setTraceId(MDC.get(TraceConstant.MDC_KEY));
        return result;
    }

    public static <T> Result<T> success(String message, T data) {
        Result<T> result = success(data);
        result.setMessage(message);
        return result;
    }

    public static <T> Result<T> error(String code, String message) {
        // 必须委托给三参版本，否则就是自己调自己，会栈溢出
        return error(code, message, null);
    }

    public static <T> Result<T> error(String code, String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(data);
        result.setTraceId(MDC.get(TraceConstant.MDC_KEY));
        return result;
    }
}