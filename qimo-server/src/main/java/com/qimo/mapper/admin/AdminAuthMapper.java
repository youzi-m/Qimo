package com.qimo.mapper.admin;

import com.qimo.pojo.entity.AdminUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 管理员认证相关的数据访问。
 */
@Mapper
public interface AdminAuthMapper {

    /**
     * 按账号查管理员行。只查 admin_user，不与 webuser 混用。
     */
    @Select("select * from admin_user where username = #{username}")
    AdminUser selectByUsername(String username);
}
