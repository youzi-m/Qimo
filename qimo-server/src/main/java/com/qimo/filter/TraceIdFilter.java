package com.qimo.filter;

import com.qimo.common.constant.TraceConstant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 给每个请求发一个 traceId。
 * 写进 MDC 让日志能串起来，同时塞到响应头，出问题时用户报这个值就能定位。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        // 写进 MDC 让日志能串起来
        MDC.put(TraceConstant.MDC_KEY, traceId);
        // 响应头也写一个，出问题时用户报这个值就能定位
        response.setHeader(TraceConstant.HEADER, traceId);

        try {
            chain.doFilter(request, response);
        } finally {
            // 线程会被复用，不清理会让下一个请求读到别人的 traceId
            MDC.remove(TraceConstant.MDC_KEY);
        }
    }
}
