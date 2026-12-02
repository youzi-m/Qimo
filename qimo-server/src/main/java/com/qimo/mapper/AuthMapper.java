package com.qimo.mapper;

import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 登录相关的数据访问。
 * 三表设计下登录要查两次：先查 webuser 校验密码，再查 user 拿根 id。
 */
@Mapper
public interface AuthMapper {

    /**
     * 按账号查 Web 账号行，用于校验密码。
     * @param username 账号
     * @return webuser 行，不存在返回 null
     */
    @Select("select * from webuser where username = #{username}")
    WebUser selectWebUserByUsername(String username);

    /**
     * 按 web_id 查用户根表行，拿到 JWT 里要用的根 id。
     * @param webId webuser.id
     * @return user 根行，不存在返回 null（理论上注册时必建，正常不会为空）
     */
    @Select("select * from user where web_id = #{webId}")
    User selectUserByWebId(Long webId);
}
