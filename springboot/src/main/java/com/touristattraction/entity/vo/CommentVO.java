package com.touristattraction.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论响应VO
 */
@Data
public class CommentVO {

    private Long id;
    private Long travelogueId;
    private Long userId;
    private String username;        // 评论者用户名
    private Long parentId;
    private Long replyToUserId;
    private String replyToUsername;  // 被回复者用户名
    private String content;
    private Integer likesCount;
    private Boolean isLikedByMe;    // 当前用户是否已点赞
    private Boolean isOwner;        // 是否是评论作者
    private LocalDateTime createdAt;

    /**
     * 子评论列表（楼中楼）
     */
    private List<CommentVO> children;

    /**
     * 子评论总数（用于"查看更多回复"）
     */
    private Integer childrenCount;
}
