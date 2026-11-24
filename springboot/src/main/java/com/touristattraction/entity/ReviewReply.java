package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评价回复实体 — 对应 review_replies 表
 */
@Data
public class ReviewReply {

    private Long id;
    private Long reviewId;
    private Long userId;          // 用户ID（管理员回复时为NULL，参考 isAdmin 字段）
    private String content;
    private Boolean isAdmin;      // 是否管理员回复
    private Boolean isDeleted;    // 软删除
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联字段（通过 LEFT JOIN users 获取，普通用户回复时有值，管理员回复时为NULL）
    private String username;
    private String avatar;
}