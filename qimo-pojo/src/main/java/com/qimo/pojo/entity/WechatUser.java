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
 * 微信账号表 wechatuser（《03-数据库设计》二.3）。
 * 存小程序端的登录凭证与资料，通过 user.wx_id 与根表一对一关联。
 * 小程序首次登录时创建，与 webuser 的昵称头像互不干扰。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("wechatuser")
public class WechatUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 微信 openid，唯一 */
    private String openid;

    /** 昵称，小程序填写，可空 */
    private String nickname;

    /** 小程序端头像，预设编号或上传后的相对路径，默认 01 */
    private String avatar;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
