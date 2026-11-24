package com.touristattraction.system.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员实体 — 对应 admin_users 表（独立于 users 表的管理员账号）
 */
@Data
public class AdminUser {

    private Long id;
    private String username;
    private String passwordHash;
    private String displayName;
    private String avatar;
    private Boolean isActive;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}