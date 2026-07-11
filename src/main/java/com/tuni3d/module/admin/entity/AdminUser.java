package com.tuni3d.module.admin.entity;

import com.tuni3d.common.entity.BaseEntity;
import com.tuni3d.common.enums.AccountStatus;
import com.tuni3d.common.enums.AdminRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "admin_users")
public class AdminUser extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private AdminRole role = AdminRole.ADMIN;

    @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;
}
