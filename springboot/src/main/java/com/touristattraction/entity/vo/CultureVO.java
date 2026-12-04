package com.touristattraction.entity.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文化内容 VO — 返回给前端的数据结构
 */
@Data
public class CultureVO {

    private Long id;
    private String title;
    private String category;
    private List<String> tags;             // 标签
    private String region;                 // 地区/城市
    private String era;                    // 年代
    private String status;                 // 状态
    private List<String> inheritors;       // 传承人列表
    private Integer views;                 // 浏览量
    private Integer favoritesCount;        // 收藏数
    private Integer experienceCount;       // 体验人次
    private BigDecimal rating;             // 平均评分
    private Integer reviewCount;           // 评价数
    private String content;
    /** 结构化详细介绍 JSON：[{title, body}] */
    private String detail;
    private List<String> images;           // 已解析为 List
    private List<Long> relatedSpots;       // 已解析为 List
    private List<Object> timeline;         // 时间线
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 高亮片段（搜索结果中匹配关键词前后的内容，含 <em> 标签）
     */
    private String highlight;
}