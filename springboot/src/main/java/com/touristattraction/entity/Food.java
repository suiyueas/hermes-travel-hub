package com.touristattraction.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 美食实体 — 对应 foods 表
 */
@Data
public class Food {

    private Long id;
    private String name;
    private String category;         // 分类（川菜、粤菜、杭帮菜等）
    private String tags;             // JSON 数组（非遗美食、网红打卡等）
    private String city;
    private String summary;
    /** 结构化详细介绍：[{title, body}] JSON */
    private String detail;
    private BigDecimal rating;       // 平均评分
    private Integer reviewCount;     // 评价数
    private String images;           // JSON 数组
    private String relatedSpots;     // JSON 数组（关联景点ID）
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
