package com.tini3d.module.auth.service.impl;

import com.tini3d.common.exception.AppException;
import com.tini3d.common.exception.ErrorCode;
import com.tini3d.common.util.JwtUtil;
import com.tini3d.module.admin.entity.AdminUser;
import com.tini3d.module.admin.repository.AdminUserRepository;
import com.tini3d.module.auth.dto.*;
import com.tini3d.module.auth.service.AuthService;
import com.tini3d.common.enums.AccountStatus;
import com.tini3d.common.enums.UserProvider;
import com.tini3d.module.notification.service.EmailService;
import com.tini3d.module.notification.service.SmsService;
import com.tini3d.module.user.entity.User;
import com.tini3d.module.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String REFRESH_PREFIX     = "refresh_token:";
    private static final String RESET_TOKEN_PREFIX = "reset_pwd:";       // value = userId
    private static final String OTP_PREFIX         = "otp:";              // value = 6-digit code
    private static final String OTP_RATE_PREFIX    = "otp_rate:";         // value = attempt count
    private static final long   RESET_TOKEN_TTL    = 60L * 60L;           // 1h
    private static final long   OTP_TTL            = 5L * 60L;            // 5 min
    private static final long   OTP_RATE_TTL       = 10L * 60L;           // 10 min window
    private static final int    OTP_RATE_LIMIT     = 3;                    // 3 sends / 10 min / phone
    private static final SecureRandom RNG = new SecureRandom();
    private static final ObjectMapper OM = new ObjectMapper();

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final EmailService emailService;
    private final SmsService   smsService;

    @Value("${jwt.refresh-token-expiry}")
    private long refreshTokenExpiry;

    @Value("${app.reset-password.url:http://localhost:5173/reset-password}")
    private String resetPasswordUrl;

    @Value("${app.oauth2.google.client-id:}")
    private String googleClientId;

    // ── Register ─────────────────────────────────────────────────────────────

    @Override
    public AuthResponse register(RegisterRequest request) {
        // VALIDATE
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        // INITIALIZE + UPDATE
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setProvider(UserProvider.EMAIL);
        user.setStatus(AccountStatus.ACTIVE);

        // COMMIT
        user = userRepository.save(user);
        return issueTokens(user.getId(), "ROLE_USER", user.getName(), user.getEmail());
    }

    // ── User login ───────────────────────────────────────────────────────────

    @Override
    public AuthResponse login(LoginRequest request) {
        // INITIALIZE
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));

        // VALIDATE
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_INACTIVE);
        }

        // COMMIT
        return issueTokens(user.getId(), "ROLE_USER", user.getName(), user.getEmail());
    }

    // ── Admin login ──────────────────────────────────────────────────────────

    @Override
    public AuthResponse adminLogin(AdminLoginRequest request) {
        // INITIALIZE
        AdminUser admin = adminUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));

        // VALIDATE
        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (admin.getStatus() == AccountStatus.INACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_INACTIVE);
        }

        // COMMIT
        String role = "ROLE_" + admin.getRole().name();
        return issueTokens(admin.getId(), role, admin.getName(), null);
    }

    // ── Refresh ──────────────────────────────────────────────────────────────

    @Override
    public AuthResponse refresh(String refreshToken) {
        // VALIDATE — token must exist in Redis whitelist
        String redisKey = REFRESH_PREFIX + refreshToken;
        String value = redisTemplate.opsForValue().get(redisKey);
        if (value == null) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }

        // INITIALIZE — parse stored "{userId}:{role}"
        String[] parts = value.split(":", 2);
        UUID userId = UUID.fromString(parts[0]);
        String role = parts[1];

        // Fetch display name for response
        String name = resolveName(userId, role);

        // COMMIT — rotate: delete old token, issue new pair
        redisTemplate.delete(redisKey);
        return issueTokens(userId, role, name, null);
    }

    // ── Logout ───────────────────────────────────────────────────────────────

    @Override
    public void logout(String refreshToken) {
        // Remove from Redis whitelist — token becomes immediately invalid
        redisTemplate.delete(REFRESH_PREFIX + refreshToken);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private AuthResponse issueTokens(UUID userId, String role, String name, String email) {
        String accessToken = jwtUtil.generateAccessToken(userId, role);
        String newRefreshToken = UUID.randomUUID().toString();

        // Whitelist the refresh token in Redis with TTL
        redisTemplate.opsForValue().set(
                REFRESH_PREFIX + newRefreshToken,
                userId + ":" + role,
                refreshTokenExpiry,
                TimeUnit.SECONDS
        );

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefreshToken)
                .userId(userId)
                .name(name)
                .role(role)
                .email(email)
                .build();
    }

    private String resolveName(UUID userId, String role) {
        if ("ROLE_USER".equals(role)) {
            return userRepository.findById(userId).map(User::getName).orElse("");
        }
        return adminUserRepository.findById(userId).map(AdminUser::getName).orElse("");
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  P2-3  Forgot / Reset Password
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        // ANTI-ENUMERATION: dù email không tồn tại, vẫn trả 200 không leak.
        Optional<User> userOpt = userRepository.findByEmail(request.getEmail());
        if (userOpt.isEmpty()) {
            log.info("forgotPassword called for non-existent email — no-op to prevent enumeration");
            return;
        }
        User user = userOpt.get();
        if (user.getProvider() != UserProvider.EMAIL) {
            // Social/phone users không có password — không thể reset, no-op.
            return;
        }

        // INITIALIZE — generate URL-safe token (32 bytes → 43 chars base64url)
        String token = generateUrlSafeToken();
        redisTemplate.opsForValue().set(
                RESET_TOKEN_PREFIX + token,
                user.getId().toString(),
                RESET_TOKEN_TTL, TimeUnit.SECONDS);

        // COMMIT — fire email with reset link
        String link = resetPasswordUrl + "?token=" + token;
        String body = String.format(
                "Chào %s,%n%nNhấp link sau để đặt lại mật khẩu TiNi 3D Store (có hiệu lực 1 giờ):%n%n%s%n%n" +
                "Nếu không phải bạn yêu cầu, bỏ qua email này.",
                user.getName(), link);
        emailService.send(user.getEmail(), "Đặt lại mật khẩu — TiNi 3D Store", body);
    }

    @Override
    public void resetPassword(ResetPasswordRequest request) {
        String redisKey = RESET_TOKEN_PREFIX + request.getToken();
        String userIdStr = redisTemplate.opsForValue().get(redisKey);
        if (userIdStr == null) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
        User user = userRepository.findById(UUID.fromString(userIdStr))
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Single-use token — xóa ngay sau khi reset
        redisTemplate.delete(redisKey);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  P2-2  Phone OTP
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void sendOtp(SendOtpRequest request) {
        String phone = normalizePhone(request.getPhone());

        // VALIDATE rate limit: 3 lần / 10 phút / phone
        String rateKey = OTP_RATE_PREFIX + phone;
        Long attempts = redisTemplate.opsForValue().increment(rateKey);
        if (attempts != null && attempts == 1L) {
            redisTemplate.expire(rateKey, OTP_RATE_TTL, TimeUnit.SECONDS);
        }
        if (attempts != null && attempts > OTP_RATE_LIMIT) {
            throw new AppException(ErrorCode.INVALID_REQUEST); // "too many requests" — đủ cho UX
        }

        // INITIALIZE — 6-digit zero-padded code
        String otp = "%06d".formatted(RNG.nextInt(1_000_000));
        redisTemplate.opsForValue().set(OTP_PREFIX + phone, otp, OTP_TTL, TimeUnit.SECONDS);

        // COMMIT — fire SMS
        smsService.send(phone, "TiNi 3D Store: mã OTP của bạn là " + otp + ". Hiệu lực 5 phút.");
    }

    @Override
    public AuthResponse verifyOtp(VerifyOtpRequest request) {
        String phone = normalizePhone(request.getPhone());
        String stored = redisTemplate.opsForValue().get(OTP_PREFIX + phone);
        if (stored == null || !stored.equals(request.getOtp())) {
            throw new AppException(ErrorCode.OTP_INVALID);
        }
        // Single-use — xóa ngay sau verify thành công
        redisTemplate.delete(OTP_PREFIX + phone);

        // Upsert user: tìm theo phone, tạo mới nếu chưa có (passwordless flow)
        User user = userRepository.findByPhone(phone).orElseGet(() -> {
            User u = new User();
            u.setPhone(phone);
            u.setName("User " + phone.substring(Math.max(0, phone.length() - 4)));
            u.setProvider(UserProvider.PHONE);
            u.setStatus(AccountStatus.ACTIVE);
            return userRepository.save(u);
        });
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_INACTIVE);
        }
        return issueTokens(user.getId(), "ROLE_USER", user.getName(), user.getEmail());
    }

    /** Normalize +84... → 0... để consistent với DB. */
    private static String normalizePhone(String phone) {
        if (phone.startsWith("+84")) return "0" + phone.substring(3);
        return phone;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  P2-1  OAuth2 Google
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public AuthResponse oauth2Google(GoogleLoginRequest request) {
        // ⚠️ STUB IMPLEMENTATION — xem noted.md
        // Real verification yêu cầu Google API Client + GOOGLE_CLIENT_ID. Hiện chỉ decode
        // JWT payload (KHÔNG verify signature) để extract email/name — chấp nhận được
        // CHỈ TRONG DEV vì attacker có thể forge idToken.
        if (googleClientId == null || googleClientId.isBlank()) {
            log.warn("⚠️ Google client ID chưa cấu hình — skip signature verify (DEV ONLY)");
        }

        JsonNode payload = decodeIdTokenPayload(request.getIdToken());
        if (payload == null) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
        String email = payload.path("email").asText(null);
        String name  = payload.path("name").asText(null);
        if (email == null || email.isBlank()) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
        if (name == null || name.isBlank()) name = email.substring(0, email.indexOf('@'));

        // Upsert: nếu user đã tồn tại với cùng email → reuse (account linking).
        // Provider có thể vẫn là EMAIL — không override để giữ password gốc.
        final String finalName = name;
        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setName(finalName);
            u.setProvider(UserProvider.GOOGLE);
            u.setStatus(AccountStatus.ACTIVE);
            return userRepository.save(u);
        });
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_INACTIVE);
        }
        return issueTokens(user.getId(), "ROLE_USER", user.getName(), user.getEmail());
    }

    private static JsonNode decodeIdTokenPayload(String idToken) {
        try {
            String[] parts = idToken.split("\\.");
            if (parts.length != 3) return null;
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            return OM.readTree(payloadBytes);
        } catch (Exception e) {
            return null;
        }
    }

    private static String generateUrlSafeToken() {
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
