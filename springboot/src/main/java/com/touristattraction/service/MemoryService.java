package com.touristattraction.service;

import com.touristattraction.entity.UserMemory;
import com.touristattraction.entity.UserTravelProfile;
import java.util.List;

/**
 * 记忆增强用户画像服务
 * 核心理念：从"猜你喜欢"到"懂你为什么喜欢"
 */
public interface MemoryService {

    /**
     * 记录用户行为记忆
     * @param userId 用户ID
     * @param memoryType 记忆类型(preference/experience/interest/habit)
     * @param category 分类(spot/food/culture/travel_style/budget/season)
     * @param entityId 关联实体ID
     * @param entityName 实体名称
     * @param memoryKey 记忆键
     * @param memoryValue 记忆值
     * @param source 来源(behavior/explicit/ai_infer)
     */
    void recordMemory(Long userId, String memoryType, String category,
                      Long entityId, String entityName, String memoryKey,
                      String memoryValue, String source);

    /**
     * 获取用户所有有效记忆
     */
    /**
     * 删除自己的记忆（校验归属，越权抛 403）
     */
    void deleteMemory(Long userId, Long memoryId);

    List<UserMemory> getUserMemories(Long userId);

    /**
     * 获取用户特定分类的记忆
     */
    List<UserMemory> getUserMemoriesByCategory(Long userId, String category);

    /**
     * 获取用户特定类型的记忆
     */
    List<UserMemory> getUserMemoriesByType(Long userId, String memoryType);

    /**
     * 获取用户Top N记忆（按强度排序）
     */
    List<UserMemory> getTopMemories(Long userId, int limit);

    /**
     * 获取或创建用户旅行画像
     */
    UserTravelProfile getOrCreateProfile(Long userId);

    /**
     * 记录旅行完成（更新画像统计）
     */
    void recordTripCompletion(Long userId, int days, double dailySpend);

    /**
     * 基于记忆生成个性化推荐上下文
     * @return 包含用户偏好的JSON字符串，供AI推荐使用
     */
    String generateRecommendationContext(Long userId);
}
