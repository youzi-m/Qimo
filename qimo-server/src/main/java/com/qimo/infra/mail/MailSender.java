package com.qimo.infra.mail;

/**
 * 邮件发送抽象（EXT-02）。
 * <p>V1 用于每日汇总与告警；V1.5 增加邮箱验证码。
 */
public interface MailSender {

    /**
     * 发送纯文本邮件。
     *
     * @param to      收件人
     * @param subject 主题
     * @param content 正文
     */
    void send(String to, String subject, String content);
}
