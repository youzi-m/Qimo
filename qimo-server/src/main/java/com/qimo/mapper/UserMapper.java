package com.qimo.mapper;

import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 用户资料相关的数据访问。
 */
@Mapper
public interface UserMapper {

    /**
     * 按根 id 查用户根表行。
     */
    @Select("select * from user where id = #{id}")
    User selectById(Long id);

    /**
     * 按 id 查 Web 账号行。
     */
    @Select("select * from webuser where id = #{id}")
    WebUser selectWebUserById(Long id);

    /**
     * 更新用户信息，只更新非空字段。
     */
    void updatePassword(WebUser webUser);
}
