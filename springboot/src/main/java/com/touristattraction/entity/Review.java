package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评价实体 — 对应 reviews 表
 */
@Data
public class Review {

    private Long id;
    private Long userId;
    private Boolean isAnonymous;  // 匿名点评：前端不展示用户名
    private Long spotId;
    /** 内容类型：spot / food / culture */
    private String contentType;
    /** 通用内容ID（spot 类型与 spotId 一致） */
    private Long contentId;
    private Integer rating;       // 1-5
    private String title;         // 评价标题（可选）
    private String content;
    private String images;        // JSON 数组
    private Integer isApproved;   // 审核状态：0待审核 1通过 2驳回
    private String rejectReason;  // 驳回理由
    private Integer likes;
    private Integer replyCount;   // 回复数
    private Integer reportCount;  // 被举报次数
    private Boolean isDeleted;    // 软删除
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联字段（非数据库字段）
    private String username;      // 用户名
    private String avatar;        // 用户头像
    private Boolean isLiked;      // 当前用户是否已点赞
}
