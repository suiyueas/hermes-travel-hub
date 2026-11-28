package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * RAG知识库文档实体
 * 存储结构化的景点、美食、文化知识，用于检索增强生成
 */
@Data
public class RagDocument {

    private Long id;
    private String docType;          // 文档类型: spot, food, culture, review, travelogue
    private Long entityId;           // 关联实体ID
    private String title;            // 标题
    private String content;          // 正文内容（用于全文检索）
    private String summary;          // 摘要
    private String tags;             // 标签（JSON数组）
    private String metadata;         // 扩展元数据（JSON）
    private Double rating;           // 评分
    private Integer viewCount;       // 浏览次数
    private Integer favoriteCount;   // 收藏次数
    private String embedding;        // 向量嵌入（可选，用于向量检索）
    private Double score;            // 本次检索的相关度（非数据库列：向量相似度或关键词命中估算）
    private Boolean isActive;        // 是否激活

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
