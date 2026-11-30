package com.touristattraction.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 文化内容实体 — 对应 cultures 表
 */
@Data
public class Culture {

    private Long id;
    private String title;
    private String category;         // 非遗、民俗、历史故事、传统技艺
    private String tags;             // JSON 数组（非遗、传统、民俗等）
    private String region;           // 地区/城市
    private String era;              // 年代：古代/近代/现代
    private String status;           // 状态：活态传承/濒危/已保护
    private String inheritors;       // 传承人JSON数组
    private Integer views;           // 浏览量
    private Integer favoritesCount;  // 收藏数
    private Integer experienceCount; // 体验人次
    private String content;          // 图文内容（文化故事）
    /** 结构化详细介绍：[{title, body}] JSON */
    private String detail;
    private BigDecimal rating;       // 平均评分
    private Integer reviewCount;     // 评价数
    private String images;           // JSON 数组
    private String relatedSpots;     // JSON 数组（关联景点ID）
    private String timeline;         // 发展时间线JSON
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
