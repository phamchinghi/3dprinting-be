package com.tini3d.module.user.service;

import com.tini3d.common.response.PageResponse;
import com.tini3d.module.user.dto.ChangePasswordRequest;
import com.tini3d.module.user.dto.UpdateUserRequest;
import com.tini3d.module.user.dto.UpdateUserStatusRequest;
import com.tini3d.module.user.dto.UserResponse;

import java.util.UUID;

public interface UserService {

    // ── Self-service (ROLE_USER) ──────────────────────────────────────────────
    UserResponse getCurrentUser();
    UserResponse updateCurrentUser(UpdateUserRequest request);
    void changePassword(ChangePasswordRequest request);

    // ── Admin operations (ROLE_ADMIN / ROLE_SUPERADMIN) ───────────────────────
    PageResponse<UserResponse> listUsers(int page, int size, String search);
    UserResponse getUserById(UUID id);
    UserResponse updateUserStatus(UUID id, UpdateUserStatusRequest request);
    void deleteUser(UUID id);
}
