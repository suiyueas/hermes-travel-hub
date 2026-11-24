package com.touristattraction.service.recommendation;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

/**
 * 协同过滤推荐结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollaborativeFilterResult {

    /**
     * 推荐的景点ID列表
     */
    private List<Long> recommendedSpotIds;

    /**
     * 推荐分数（0-1）
     */
    private Map<Long, Double> spotScores;

    /**
     * 推荐类型
     */
    private String recommendType; // USER_BASED, ITEM_BASED, HYBRID

    /**
     * 相似用户数量
     */
    private int similarUserCount;

    /**
     * 置信度
     */
    private double confidence;
}
