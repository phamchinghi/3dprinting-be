package com.tini3d.module.notification.service.impl;

import com.tini3d.module.notification.service.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * P2-2: SMS sender wrapper. Dev mode log OTP ra console; production cần integrate
 * SpeedSMS hoặc tương đương (Twilio/AWS SNS). Stub-only ở phase hiện tại — xem noted.md.
 */
@Slf4j
@Service
public class SmsServiceImpl implements SmsService {

    @Value("${app.sms.speedsms.api-key:}") private String apiKey;

    @Override
    public void send(String phone, String message) {
        if (apiKey == null || apiKey.isBlank()) {
            // DEV mode: log OTP/SMS content. User dev đọc từ terminal.
            log.info("\n📱 [SMS DEV-MODE — SpeedSMS API key chưa cấu hình]\nTo: {}\n{}\n", phone, message);
            return;
        }
        // TODO: integrate SpeedSMS REST API (POST https://api.speedsms.vn/index.php/sms/send)
        // Stub: log warning trong production để alert admin chưa hook xong.
        log.warn("SMS production not yet implemented — see noted.md. Phone={}, msg={}", phone, message);
    }
}
