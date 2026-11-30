package com.qimo.infra.mail;

import org.springframework.stereotype.Component;

/**
 * SMTP 实现。
 * <p>汇总邮件失败仅记日志，不影响主流程（EXT-02）。
 */
@Component
public class SmtpMailSender implements MailSender {

    @Override
    public void send(String to, String subject, String content) {
        throw new UnsupportedOperationException("SmtpMailSender.send 待实现");
    }
}
