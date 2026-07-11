package com.tuni3d.module.user.service;

import com.tuni3d.common.response.PageResponse;
import com.tuni3d.module.user.dto.ChangePasswordRequest;
import com.tuni3d.module.user.dto.UpdateUserRequest;
import com.tuni3d.module.user.dto.UpdateUserStatusRequest;
import com.tuni3d.module.user.dto.UserResponse;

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
