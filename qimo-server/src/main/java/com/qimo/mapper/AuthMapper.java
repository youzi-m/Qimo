package com.qimo.mapper;

import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

/**
 * 认证相关的数据访问。
 */
@Mapper
public interface AuthMapper {

    /**
     * 按账号查 Web 账号行。
     */
    @Select("select * from webuser where username = #{username}")
    WebUser selectWebUserByUsername(String username);

    /**
     * 按 web_id 查用户根表行。
     */
    @Select("select * from user where web_id = #{webId}")
    User selectUserByWebId(Long webId);

    /**
     * 新增 Web 账号，插入后把自增主键回填到 id 字段。
     */
    @Insert("insert into webuser (username, password_hash, avatar, create_time, update_time) " +
            "values (#{username}, #{passwordHash}, #{avatar}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertWebUser(WebUser webUser);

    /**
     * 新增用户根表行，插入后把自增主键回填到 id 字段。
     */
    @Insert("insert into user (web_id, create_time, update_time) " +
            "values (#{webId}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertUser(User user);
}
