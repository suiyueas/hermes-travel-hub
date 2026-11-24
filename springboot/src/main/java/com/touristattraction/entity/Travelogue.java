package com.touristattraction.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 游记实体 — 对应 travelogues 表
 */
@Data
public class Travelogue {

    private Long id;
    private Long userId;
    private Long tripId;           // 关联行程
    private String title;
    private String content;        // 富文本
    private String style;          // 写作风格
    private String images;         // JSON 数组
    private String coverImage;     // 封面图URL
    private String destination;    // 目的地/城市
    private Integer tripDays;      // 行程天数
    private BigDecimal avgCost;    // 人均花费
    private String travelSeason;   // 出行季节
    private String travelStyle;    // 游玩方式JSON数组
    private String tags;           // 分类标签JSON数组
    private String relatedSpotIds; // 关联景点ID JSON数组
    private String relatedFoodIds; // 关联美食ID JSON数组
    private String relatedCultureIds; // 关联文化ID JSON数组
    private String spotIds;        // 关联景点 ID JSON 数组（由 DTO 传入，可存入 content 或扩展字段）
    private Boolean isAiGenerated;
    private String status;         // DRAFT / PUBLISHED
    private Integer views;
    private Integer likesCount;    // 点赞数
    private Integer commentsCount; // 评论数
    private Integer favoritesCount; // 收藏数
    private String rejectReason;    // 驳回原因
    private String authorName;      // 作者用户名（JOIN 查询时填充，非数据库字段）
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
