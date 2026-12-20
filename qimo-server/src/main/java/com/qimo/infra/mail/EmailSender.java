package com.qimo.infra.mail;

/**
 * 邮件发送出口。目前只用于注册邮箱验证码。
 */
public interface EmailSender {

    /**
     * 发送注册验证码邮件。
     *
     * @param to         收件邮箱（已规范化）
     * @param code       6 位数字验证码
     * @param ttlSeconds 验证码有效期（秒），用于邮件文案
     */
    void sendRegisterCode(String to, String code, int ttlSeconds);
}
