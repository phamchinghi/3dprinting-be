package com.tuni3d.module.notification.service;

public interface SmsService {

    /**
     * Gửi SMS — implementation real dùng SpeedSMS API; dev mode log ra console.
     * Production cần cấu hình `SPEEDSMS_API_KEY` + `SPEEDSMS_SENDER` — xem noted.md.
     */
    void send(String phone, String message);
}
