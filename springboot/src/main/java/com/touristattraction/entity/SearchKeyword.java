package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 搜索同义词实体 — 对应 search_keywords 表
 */
@Data
public class SearchKeyword {

    private Long id;
    private String keyword;
    private String synonyms;       // JSON 数组
    private String category;
    private LocalDateTime createdAt;
}
