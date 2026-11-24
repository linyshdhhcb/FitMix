package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpEmailCodeSender implements EmailCodeSender {
    private final JavaMailSender mailSender;
    private final AuthProperties properties;

    public SmtpEmailCodeSender(JavaMailSender mailSender, AuthProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void send(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(email);
        message.setSubject("FitMix 登录验证码");
        message.setText("你的 FitMix 登录验证码是：%s。验证码将在 %d 分钟后过期。"
                .formatted(code, properties.codeTtl().toMinutes()));
        mailSender.send(message);
    }
}
