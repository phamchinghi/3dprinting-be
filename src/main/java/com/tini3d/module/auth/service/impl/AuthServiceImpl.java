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
import com.tini3d.module.user.entity.User;
import com.tini3d.module.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String REFRESH_PREFIX = "refresh_token:";

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.refresh-token-expiry}")
    private long refreshTokenExpiry;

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
}
