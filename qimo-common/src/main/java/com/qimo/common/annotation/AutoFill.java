package com.qimo.common.annotation;

import com.qimo.common.enumeration.OperationType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自动填充注解，标在 Mapper 方法上。
 * <p>由 qimo-server 的 MybatisPlusConfig 中的拦截器解析，统一填充 create_time / update_time。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AutoFill {

    /** 本次操作类型 */
    OperationType value();
}
