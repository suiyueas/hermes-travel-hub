package com.touristattraction.service.recommendation;

import java.util.List;

/**
 * 协同过滤推荐服务接口
 * 实现基于用户和基于物品的协同过滤算法
 */
public interface CollaborativeFilterService {

    /**
     * 基于用户的协同过滤推荐
     * 找到与目标用户行为相似的用户，推荐他们喜欢的物品
     *
     * @param userId 目标用户ID
     * @param limit 推荐数量
     * @return 推荐结果
     */
    CollaborativeFilterResult userBasedRecommend(Long userId, int limit);

    /**
     * 基于物品的协同过滤推荐
     * 找到与用户已喜欢物品相似的物品进行推荐
     *
     * @param userId 目标用户ID
     * @param limit 推荐数量
     * @return 推荐结果
     */
    CollaborativeFilterResult itemBasedRecommend(Long userId, int limit);

    /**
     * 混合协同过滤推荐
     * 结合用户协同和物品协同的结果
     *
     * @param userId 目标用户ID
     * @param limit 推荐数量
     * @return 推荐结果
     */
    CollaborativeFilterResult hybridRecommend(Long userId, int limit);

    /**
     * 计算用户相似度
     *
     * @param userId1 用户1
     * @param userId2 用户2
     * @return 相似度分数（0-1）
     */
    double calculateUserSimilarity(Long userId1, Long userId2);

    /**
     * 计算物品相似度
     *
     * @param spotId1 物品1
     * @param spotId2 物品2
     * @return 相似度分数（0-1）
     */
    double calculateItemSimilarity(Long spotId1, Long spotId2);

    /**
     * 获取用户相似用户列表
     *
     * @param userId 目标用户ID
     * @param limit 返回数量
     * @return 相似用户ID列表
     */
    List<Long> getSimilarUsers(Long userId, int limit);

    /**
     * 获取物品相似物品列表
     *
     * @param spotId 目标物品ID
     * @param limit 返回数量
     * @return 相似物品ID列表
     */
    List<Long> getSimilarItems(Long spotId, int limit);
}
