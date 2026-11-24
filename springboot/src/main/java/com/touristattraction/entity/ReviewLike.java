package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评价点赞实体 — 对应 review_likes 表
 */
@Data
public class ReviewLike {

    private Long id;
    private Long reviewId;
    private Long userId;
    private LocalDateTime createdAt;
}
