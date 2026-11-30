package com.qimo.common.result;

import com.qimo.common.constant.CodeConstant;
import com.qimo.common.constant.MessageConstant;
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结构。
 * <p>契约见《04-接口设计》1.3：{@code { code, message, data, traceId }}。
 * <p>业务失败一律 HTTP 200 + code != 0，只有鉴权失败返回 HTTP 401。
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业务码，"0" 表示成功，其余见 {@link CodeConstant} */
    private String code;

    /** 提示信息，成功时为 "ok" */
    private String message;

    /** 业务数据，无返回内容时为 null */
    private T data;

    /** 链路标识，由 TraceIdFilter 回填 */
    private String traceId;

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(CodeConstant.SUCCESS);
        result.setMessage(MessageConstant.OK);
        result.setData(data);
        return result;
    }

    public static <T> Result<T> success(String message, T data) {
        Result<T> result = success(data);
        result.setMessage(message);
        return result;
    }

    public static <T> Result<T> error(String code, String message) {
        return error(code, message, null);
    }

    public static <T> Result<T> error(String code, String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(data);
        return result;
    }
}
