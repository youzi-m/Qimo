package com.qimo.mapper.user;

import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.entity.WechatUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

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
     * 更新 Web 账号，只更新实体里非空的字段（XML 动态 SQL）。
     */
    void updateWebUser(WebUser webUser);

    /**
     * 按 id 查微信账号行。
     */
    @Select("select * from wechatuser where id = #{id}")
    WechatUser selectWechatUserById(Long id);

    /**
     * 更新微信账号，只更新实体里非空的字段（XML 动态 SQL）。
     */
    void updateWechatUser(WechatUser wechatUser);
}
