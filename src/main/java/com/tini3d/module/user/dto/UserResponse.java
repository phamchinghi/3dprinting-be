package com.tini3d.module.user.dto;

import com.tini3d.common.enums.AccountStatus;
import com.tini3d.common.enums.UserProvider;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class UserResponse {
    private UUID id;
    private String name;
    private String email;
    private String phone;
    private String avatarUrl;
    private UserProvider provider;
    private AccountStatus status;
    private int orderCount;
    private Instant createdAt;
}