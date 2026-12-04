package com.touristattraction.system.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体 — 对应 users 表
 */
@Data
public class User {

    private Long id;
    private String username;
    private String email;
    private String phone;
    private String passwordHash;
    private String role;          // USER / ADMIN
    private Integer memberLevel;  // 0=免费 1=VIP (兼容旧数据)
    private Integer memberPoints; // 会员积分
    private Integer memberLevelId; // 会员等级ID (关联member_levels表)
    private String preferences;   // JSON
    private Boolean personalizationEnabled; // 个性化推荐开关
    private Integer aiRetentionDays;        // AI 会话保留天数
    private String avatar;                  // 头像URL
    private Integer status;         // 账号状态：1=正常 0=禁用
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}