package com.qimo.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户根表 user（《03-数据库设计》二.1）。
 * 这是唯一的用户身份，JWT 的 userId 和所有业务表的 user_id 都指向本表 id。
 * 它不存凭证和资料，只记录这个用户挂了哪几种登录方式。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键，即 JWT userId 与业务表 user_id */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Web 账号 id，逻辑外键 → webuser.id，可空 */
    private Long webId;

    /** 微信账号 id，逻辑外键 → wechatuser.id，可空 */
    private Long wxId;

    /** 创建时间，即该用户进入系统的时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
