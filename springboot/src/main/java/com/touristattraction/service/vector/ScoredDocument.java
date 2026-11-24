package com.touristattraction.service.vector;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * 带评分的文档（向量检索结果）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoredDocument {

    private Long id;            // 文档ID
    private String docType;     // 文档类型: spot, food, culture, travelogue
    private Long entityId;      // 关联实体ID
    private String title;       // 标题
    private String content;     // 内容
    private String summary;     // 摘要
    private Double score;       // 相似度分数
    private String highlight;   // 高亮片段
}
