package com.qimo.common.constant;

/**
 * traceId 用的两个常量。
 * 放在 common 是因为过滤器在 server 模块写、Result 在 common 模块读。
 */
public final class TraceConstant {

    private TraceConstant() {
    }

    /** MDC 的 key，要和 application.yml 日志格式里的 %X{traceId} 对上 */
    public static final String MDC_KEY = "traceId";

    /** 响应头名，出问题时让用户报这个值就能查日志 */
    public static final String HEADER = "X-Trace-Id";
}
