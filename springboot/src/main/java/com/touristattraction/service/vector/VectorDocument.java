package com.touristattraction.service.vector;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.Map;

/**
 * 向量文档（用于索引）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VectorDocument {

    private Long id;            // 文档ID
    private String docType;     // 文档类型: spot, food, culture, travelogue
    private Long entityId;      // 关联实体ID
    private String title;       // 标题
    private String content;     // 内容（用于向量化）
    private String summary;     // 摘要
    private String tags;        // 标签（JSON）
    private Double rating;      // 评分
    private Integer viewCount;  // 浏览次数
    private Integer favoriteCount; // 收藏次数
    private String city;        // 城市
    private String category;    // 分类
    private Map<String, Object> metadata; // 扩展元数据
}
