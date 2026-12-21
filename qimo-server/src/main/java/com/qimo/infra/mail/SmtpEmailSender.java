package com.qimo.infra.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.UnsupportedEncodingException;

/**
 * 通过 SMTP 发送邮箱验证码邮件（注册 / 修改邮箱）。
 * <p>SMTP 参数在 {@code spring.mail.*}，发件地址与显示名在 {@code qimo.mail.*}，均走环境变量。
 */
@Component
public class SmtpEmailSender implements EmailSender {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${qimo.mail.from:}")
    private String from;

    @Value("${qimo.mail.from-name:柚一题}")
    private String fromName;

    @Override
    public void sendCode(String scene, String to, String code, int ttlSeconds) {
        boolean change = EmailCodeService.SCENE_CHANGE.equals(scene);
        String subject = change ? "【柚一题】修改邮箱验证码" : "【柚一题】注册验证码";
        String lead = change ? "你正在修改账号邮箱，验证码是：" : "你的注册验证码是：";
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            if (StringUtils.hasText(fromName)) {
                helper.setFrom(from, fromName);
            } else {
                helper.setFrom(from);
            }
            helper.setTo(to);
            helper.setSubject(subject);
            int minutes = Math.max(1, ttlSeconds / 60);
            helper.setText(lead + code + "\n\n"
                    + minutes + " 分钟内有效，请尽快填写。如非本人操作，请忽略本邮件。", false);
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException ex) {
            throw new IllegalStateException("验证码邮件发送失败", ex);
        }
    }
}
