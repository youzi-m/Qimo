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
 * 管理员表。
 * 只用于登录管理端，与刷题用户根表完全独立；密码以 BCrypt 哈希保存。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("admin_user")
public class AdminUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键，即管理员 JWT 的 adminId */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 管理员账号，唯一 */
    private String username;

    /** 密码哈希，BCrypt(strength=10) */
    private String passwordHash;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
