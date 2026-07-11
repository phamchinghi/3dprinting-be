package com.tuni3d.module.notification.service.impl;

import com.tuni3d.module.notification.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * P2-3: Email sender wrapper. Khi `spring.mail.host` chưa cấu hình, JavaMailSender
 * Spring auto-config vẫn được tạo nhưng `send()` sẽ throw — fallback log thay throw
 * để dev flow (forgot-password, OTP fallback) không fail khi SMTP server chưa sẵn.
 *
 * Production phải cấu hình `SMTP_HOST/USER/PASSWORD` env vars — xem noted.md.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.host:}") private String mailHost;
    @Value("${app.mail.from:noreply@tini3d.local}") private String from;

    @Override
    public void send(String to, String subject, String body) {
        if (mailHost == null || mailHost.isBlank()) {
            // DEV mode: log ra console thay vì send thật. User dev thấy log → copy
            // link/OTP từ terminal khi test.
            log.info("\n📧 [EMAIL DEV-MODE — SMTP chưa cấu hình]\nTo:      {}\nSubject: {}\n{}\n", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
        } catch (Exception e) {
            log.error("Email send failed to={}: {}", to, e.getMessage());
            // Không throw — user-facing flow (forgot password) không nên phụ thuộc
            // strict vào email delivery. Token vẫn ở Redis, user kiểm tra inbox.
        }
    }
}
