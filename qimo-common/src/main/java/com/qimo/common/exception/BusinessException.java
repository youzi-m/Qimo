package com.qimo.common.exception;

import com.qimo.common.constant.CodeConstant;
import com.qimo.common.constant.MessageConstant;
import lombok.Getter;

/**
 * 通用业务异常。
 * <p>A0400 时可通过 {@code data} 携带 {@code { "field": "username" }}，见《04-接口设计》1.4。
 */
@Getter
public class BusinessException extends BaseException {

    private static final long serialVersionUID = 1L;

    /** 附加数据，一般为 { field: xxx }；无则为 null */
    private final Object data;

    public BusinessException(String code, String message) {
        this(code, message, null);
    }

    public BusinessException(String code, String message, Object data) {
        super(code, message);
        this.data = data;
    }

    /** 参数非法，data.field 指出错字段 */
    public static BusinessException paramInvalid(String field) {
        return new BusinessException(CodeConstant.PARAM_INVALID, MessageConstant.PARAM_INVALID, java.util.Map.of("field", field));
    }

    /** 资源不存在 */
    public static BusinessException notFound(String message) {
        return new BusinessException(CodeConstant.NOT_FOUND, message);
    }

    /** 越权 */
    public static BusinessException forbidden() {
        return new BusinessException(CodeConstant.FORBIDDEN, MessageConstant.FORBIDDEN);
    }
}
