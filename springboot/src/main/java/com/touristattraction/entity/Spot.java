package com.touristattraction.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 景点实体 — 对应 spots 表
 */
@Data
public class Spot {

    private Long id;
    private String name;
    private String category;         // 分类（自然风光、历史古迹等）
    private String province;
    private String city;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String tags;             // JSON 数组
    private BigDecimal rating;
    private Integer reviewCount;       // 评价数

    // 显式 setter，确保 MyBatis 反射能找到
    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }

    private String openingHours;
    private BigDecimal ticketPrice;
    private String images;           // JSON 数组
    private String summary;
    /** 结构化详细介绍：[{title, body}] JSON */
    private String detail;
    private Integer suggestedDuration; // 建议游玩时长(小时)
    private Integer seasonalWeight;    // 季节推荐权重
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
