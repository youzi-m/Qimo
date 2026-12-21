package com.qimo.infra.mail;

/**
 * 邮件发送出口。目前用于邮箱验证码（注册 / 修改邮箱）。
 */
public interface EmailSender {

    /**
     * 发送邮箱验证码邮件。
     *
     * @param scene      验证码场景：{@link EmailCodeService#SCENE_REGISTER} 注册 / {@link EmailCodeService#SCENE_CHANGE} 修改邮箱
     * @param to         收件邮箱（已规范化）
     * @param code       6 位数字验证码
     * @param ttlSeconds 验证码有效期（秒），用于邮件文案
     */
    void sendCode(String scene, String to, String code, int ttlSeconds);
}
