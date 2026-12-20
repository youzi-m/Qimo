package com.qimo.mapper.user;

import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.entity.WechatUser;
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
     * 按邮箱查 Web 账号行（邮箱入库前已规范化为小写）。
     */
    @Select("select * from webuser where email = #{email}")
    WebUser selectWebUserByEmail(String email);

    /**
     * 按 web_id 查用户根表行。
     */
    @Select("select * from user where web_id = #{webId}")
    User selectUserByWebId(Long webId);

    /**
     * 按 wx_id 查用户根表行。
     */
    @Select("select * from user where wx_id = #{wxId}")
    User selectUserByWxId(Long wxId);

    /**
     * 按 openid 查微信账号行。
     */
    @Select("select * from wechatuser where openid = #{openid}")
    WechatUser selectWechatUserByOpenid(String openid);

    /**
     * 新增 Web 账号，插入后把自增主键回填到 id 字段。
     */
    @Insert("insert into webuser (username, password_hash, email, avatar, create_time, update_time) " +
            "values (#{username}, #{passwordHash}, #{email}, #{avatar}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertWebUser(WebUser webUser);

    /**
     * 新增用户根表行，插入后把自增主键回填到 id 字段。
     * web_id / wx_id 按登录方式二选一，未用的留 NULL。
     */
    @Insert("insert into user (web_id, wx_id, create_time, update_time) " +
            "values (#{webId}, #{wxId}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertUser(User user);

    /**
     * 新增微信账号，插入后把自增主键回填到 id 字段。
     */
    @Insert("insert into wechatuser (openid, nickname, avatar, create_time, update_time) " +
            "values (#{openid}, #{nickname}, #{avatar}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertWechatUser(WechatUser wechatUser);

}
