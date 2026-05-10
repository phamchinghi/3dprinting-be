package com.tini3d.module.user.entity;

import com.tini3d.common.entity.BaseEntity;
import com.tini3d.common.enums.AccountStatus;
import com.tini3d.common.enums.UserProvider;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(unique = true, length = 255)
    private String email;

    @Column(unique = true, length = 20)
    private String phone;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(nullable = false)
    private UserProvider provider;

    @Column(name = "provider_id", length = 255)
    private String providerId;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "order_count", nullable = false)
    private int orderCount = 0;

    @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;
}
