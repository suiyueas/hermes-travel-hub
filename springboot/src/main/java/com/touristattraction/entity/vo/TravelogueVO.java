package com.touristattraction.entity.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 游记详情响应
 */
@Data
public class TravelogueVO {

    private Long id;
    private Long userId;
    private String username;        // 作者用户名
    private Long tripId;
    private String title;
    private String content;
    private String style;
    private List<String> images;
    private String coverImage;      // 封面图URL
    private String destination;     // 目的地/城市
    private Integer tripDays;       // 行程天数
    private BigDecimal avgCost;     // 人均花费
    private String travelSeason;    // 出行季节
    private List<String> travelStyle; // 游玩方式
    private List<String> tags;      // 分类标签
    private List<Long> relatedSpotIds;  // 关联景点ID
    private List<Long> relatedFoodIds;  // 关联美食ID
    private List<Long> relatedCultureIds; // 关联文化ID
    private String spotIds;
    private Boolean isAiGenerated;
    private String status;
    private Integer views;
    private Integer likesCount;     // 点赞数
    private Integer commentsCount;  // 评论数
    private Integer favoritesCount; // 收藏数
    private Boolean isLikedByMe;    // 当前用户是否已点赞
    private Boolean isFollowingAuthor; // 是否关注了作者
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ========== 审核相关字段 ==========
    private String rejectReason;    // 驳回原因
    private String authorName;      // 作者用户名

    /**
     * 高亮片段（搜索结果中匹配关键词前后的内容，含 <em> 标签）
     */
    private String highlight;
}
