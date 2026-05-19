package com.tini3d.module.auth.service;

import com.tini3d.module.auth.dto.*;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse adminLogin(AdminLoginRequest request);
    AuthResponse refresh(String refreshToken);
    void logout(String refreshToken);

    // ── P2-3: Email forgot/reset password ────────────────────────────────────
    /** Generate token + lưu Redis 1h + gửi email link reset. Idempotent — email không tồn tại vẫn trả 200 (anti-enumeration). */
    void forgotPassword(ForgotPasswordRequest request);
    void resetPassword(ResetPasswordRequest request);

    // ── P2-2: Phone OTP ──────────────────────────────────────────────────────
    void sendOtp(SendOtpRequest request);
    AuthResponse verifyOtp(VerifyOtpRequest request);

    // ── P2-1: OAuth2 Google ──────────────────────────────────────────────────
    AuthResponse oauth2Google(GoogleLoginRequest request);
}
