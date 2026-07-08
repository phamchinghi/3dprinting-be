package com.tini3d.module.notification.service;

public interface EmailService {

    /**
     * Gửi email plain-text. Implementation real dùng Spring Mail (SMTP);
     * dev mode log ra console nếu `spring.mail.host` không cấu hình.
     */
    void send(String to, String subject, String body);
}
