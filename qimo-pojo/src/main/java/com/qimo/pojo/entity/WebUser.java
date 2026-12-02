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
 * Web 账号表 webuser（《03-数据库设计》二.2）。
 * 存 Web 端的登录凭证与资料，通过 user.web_id 与根表一对一关联。
 * 登录时先查这张表校验密码，再拿 web_id 去 user 表取根 id。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("webuser")
public class WebUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号，唯一，3–20 位 */
    private String username;

    /** 密码哈希，BCrypt */
    private String passwordHash;

    /** 注册邮箱，可空，V1.5 启用 */
    private String email;

    /** Web 端头像，预设编号 01–05 或上传后的相对路径，注册默认 01 */
    private String avatar;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
