package com.qimo.common.enumeration;

/**
 * 数据库操作类型，供 MyBatis 自动填充拦截器区分 insert / update。
 */
public enum OperationType {

    /** 插入操作 */
    INSERT,

    /** 更新操作 */
    UPDATE
}
