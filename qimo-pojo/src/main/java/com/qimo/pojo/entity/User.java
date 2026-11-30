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
 * 用户表 user（《03-数据库设计》二.1）。
 * <p>openid 与 username 至少有一个；两者都有即为已绑定。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 微信 openid，唯一，可空 */
    private String openid;

    /** 账号，唯一，可空 */
    private String username;

    /** 密码哈希（BCrypt），可空 */
    private String passwordHash;

    /** 注册邮箱，唯一，可空；V1 不写入，V1.5 启用 */
    private String email;

    /** 昵称，小程序填写 */
    private String nickname;

    /** 头像地址（预设或上传） */
    private String avatar;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
