package com.qimo.service.user;

import com.qimo.pojo.dto.ChangePasswordDTO;
import com.qimo.pojo.dto.UpdateAvatarDTO;
import com.qimo.pojo.dto.UpdateEmailDTO;
import com.qimo.pojo.dto.UpdateNicknameDTO;
import com.qimo.pojo.dto.UpdateUsernameDTO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户资料业务。
 */
public interface UserService {

    /**
     * 修改密码。
     *
     * @param dto 原密码与新密码
     */
    void changePassword(ChangePasswordDTO dto);

    /**
     * 修改用户名。
     *
     * @param dto 新用户名
     * @return 修改后的用户名
     */
    String updateUsername(UpdateUsernameDTO dto);

    /**
     * 修改头像。
     *
     * @param dto 预设头像编号
     * @return 头像完整地址
     */
    String updateAvatar(UpdateAvatarDTO dto);

    /**
     * 修改昵称。
     *
     * @param dto 新昵称
     * @return 修改后的昵称
     */
    String updateNickname(UpdateNicknameDTO dto);

    /**
     * 上传头像。
     *
     * @param file 头像图片文件
     * @return 新头像完整地址
     */
    String uploadAvatar(MultipartFile file);

    /**
     * 发送修改邮箱验证码（发到新邮箱）。
     *
     * @param email 新邮箱
     */
    void sendChangeEmailCode(String email);

    /**
     * 修改邮箱：校验新邮箱验证码后更新 webuser.email。
     *
     * @param dto 新邮箱与验证码
     * @return 修改后的邮箱
     */
    String updateEmail(UpdateEmailDTO dto);
}
