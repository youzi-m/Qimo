package com.qimo.service.auth;

import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.LoginDTO;
import com.qimo.pojo.dto.RegisterDTO;
import com.qimo.pojo.dto.UpdateProfileDTO;
import com.qimo.pojo.dto.WechatLoginDTO;
import com.qimo.pojo.vo.LoginVO;
import com.qimo.pojo.vo.UserVO;
import com.qimo.pojo.vo.WechatLoginVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 账号服务（FR-AUTH-01~04、06、07）。绑定为 V1.5。
 */
public interface AuthService {

    /** 账号密码注册，不签发 token（FR-AUTH-02） */
    void register(RegisterDTO dto);

    /** 账号密码登录，签发 JWT（FR-AUTH-03） */
    LoginVO login(LoginDTO dto);

    /** 小程序微信登录，首次自动建号（FR-AUTH-01） */
    WechatLoginVO wechatLogin(WechatLoginDTO dto);

    /** 退出登录，删除 Redis 会话（FR-AUTH-04） */
    void logout();

    /** 修改密码，并注销该账号其他会话（FR-AUTH-07） */
    void changePassword(ChangePasswordDTO dto);

    /** 修改昵称与头像（FR-AUTH-06） */
    void updateProfile(UpdateProfileDTO dto);

    /** 上传自定义头像，返回新头像 URL（FR-AUTH-06） */
    String uploadAvatar(MultipartFile file);

    /** 获取当前登录用户（《04-接口设计》3.1） */
    UserVO getCurrentUser();
}
