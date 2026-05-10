package com.tini3d.module.user.service.impl;

import com.tini3d.common.exception.AppException;
import com.tini3d.common.exception.ErrorCode;
import com.tini3d.common.response.PageResponse;
import com.tini3d.common.util.SecurityUtil;
import com.tini3d.module.user.dto.ChangePasswordRequest;
import com.tini3d.module.user.dto.UpdateUserRequest;
import com.tini3d.module.user.dto.UpdateUserStatusRequest;
import com.tini3d.module.user.dto.UserResponse;
import com.tini3d.module.user.entity.User;
import com.tini3d.module.user.mapper.UserMapper;
import com.tini3d.module.user.repository.UserRepository;
import com.tini3d.module.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    // ── Self-service ─────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        UUID id = SecurityUtil.currentUserId();
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return userMapper.toResponse(user);
    }

    @Override
    public UserResponse updateCurrentUser(UpdateUserRequest request) {
        // INITIALIZE
        UUID id = SecurityUtil.currentUserId();
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // VALIDATE — phone uniqueness check only when changing
        if (request.getPhone() != null
                && !request.getPhone().equals(user.getPhone())
                && userRepository.existsByPhone(request.getPhone())) {
            throw new AppException(ErrorCode.PHONE_ALREADY_EXISTS);
        }

        // UPDATE — null fields are skipped (partial update)
        if (request.getName() != null)      user.setName(request.getName());
        if (request.getPhone() != null)     user.setPhone(request.getPhone());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());

        // COMMIT
        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        // INITIALIZE
        UUID id = SecurityUtil.currentUserId();
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // VALIDATE — social-login users have no password to change
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        // UPDATE + COMMIT
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    // ── Admin operations ─────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(int page, int size, String search) {
        // API uses 1-based paging; Spring Data uses 0-based
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.min(Math.max(1, size), 100);

        Pageable pageable = PageRequest.of(
                pageIndex,
                pageSize,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<User> users;

        if (search == null || search.isBlank()) {
            users = userRepository.findAll(pageable);
        } else {
            users = userRepository.search(search.trim(), pageable);
        }
        Page<UserResponse> result = users.map(userMapper::toResponse);
        return PageResponse.from(result);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return userMapper.toResponse(user);
    }

    @Override
    public UserResponse updateUserStatus(UUID id, UpdateUserStatusRequest request) {
        // INITIALIZE
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // UPDATE + COMMIT
        user.setStatus(request.getStatus());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    public void deleteUser(UUID id) {
        // VALIDATE
        if (!userRepository.existsById(id)) {
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }
        // COMMIT — orders.user_id has ON DELETE SET NULL, so order history is preserved
        userRepository.deleteById(id);
    }
}
