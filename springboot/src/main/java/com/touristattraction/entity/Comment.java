package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论实体 — 对应 comments 表
 */
@Data
public class Comment {

    private Long id;
    private Long travelogueId;     // 游记ID
    private Long cultureId;        // 文化内容ID
    private String contentType;    // 内容类型：travelogue/culture
    private Long userId;           // 评论用户ID
    private Long parentId;         // 父评论ID (null为一级评论)
    private Long replyToUserId;    // 被回复用户ID
    private String content;        // 评论内容
    private Integer likesCount;    // 点赞数
    private Integer status;        // 审核状态：0待审 1通过 2驳回
    private String rejectReason;   // 驳回理由
    private Boolean isDeleted;     // 是否删除(软删除)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
