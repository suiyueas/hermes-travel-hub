package com.touristattraction.entity.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 美食 VO — 返回给前端的数据结构
 */
@Data
public class FoodVO {

    private Long id;
    private String name;
    private String category;           // 分类
    private List<String> tags;         // 标签
    private String city;
    private String summary;
    /** 结构化详细介绍 JSON：[{title, body}] */
    private String detail;
    private BigDecimal rating;           // 平均评分
    private Integer reviewCount;         // 评价数
    private List<String> images;           // 已解析为 List
    private List<Long> relatedSpots;       // 已解析为 List
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 高亮片段（搜索结果中匹配关键词前后的内容，含 <em> 标签）
     */
    private String highlight;
}