package com.tini3d.module.auth.controller;

import com.tini3d.common.response.ApiResponse;
import com.tini3d.module.auth.dto.*;
import com.tini3d.module.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth", description = "Authentication — register, login, token refresh, logout")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Register with email + password")
    @PostMapping("/auth/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful", authService.register(request)));
    }

    @Operation(summary = "Login with email + password (storefront user)")
    @PostMapping("/auth/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.login(request)));
    }

    @Operation(summary = "Admin login with username + password")
    @PostMapping("/admin/auth/login")
    public ResponseEntity<ApiResponse<AuthResponse>> adminLogin(
            @Valid @RequestBody AdminLoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.adminLogin(request)));
    }

    @Operation(summary = "Exchange refresh token for a new access token (rotates refresh token)")
    @PostMapping("/auth/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", authService.refresh(request.getRefreshToken())));
    }

    @Operation(summary = "Logout — invalidates the refresh token immediately")
    @PostMapping("/auth/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully", null));
    }

    // ── P2-3: Forgot / Reset Password ────────────────────────────────────────

    @Operation(summary = "Request password reset email — luôn trả 200 dù email tồn tại hay không (anti-enumeration)")
    @PostMapping("/auth/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success(
                "Nếu email tồn tại, link reset đã được gửi", null));
    }

    @Operation(summary = "Reset password with token from email — single-use, TTL 1h")
    @PostMapping("/auth/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Mật khẩu đã được cập nhật", null));
    }

    // ── P2-2: Phone OTP ──────────────────────────────────────────────────────

    @Operation(summary = "Send OTP to phone (VN format) — rate limit 3 lần / 10 phút / phone, TTL 5 phút")
    @PostMapping("/auth/otp/send")
    public ResponseEntity<ApiResponse<Void>> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        authService.sendOtp(request);
        return ResponseEntity.ok(ApiResponse.success("OTP đã được gửi", null));
    }

    @Operation(summary = "Verify OTP and login (passwordless flow — tạo user nếu chưa tồn tại)")
    @PostMapping("/auth/otp/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.verifyOtp(request)));
    }

    // ── P2-1: OAuth2 Google ──────────────────────────────────────────────────

    @Operation(summary = "OAuth2 Google login — verify idToken từ Google Sign-In SDK, upsert user")
    @PostMapping("/auth/oauth2/google")
    public ResponseEntity<ApiResponse<AuthResponse>> oauth2Google(@Valid @RequestBody GoogleLoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.oauth2Google(request)));
    }
}
