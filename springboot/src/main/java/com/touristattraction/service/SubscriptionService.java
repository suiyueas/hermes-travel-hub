package com.touristattraction.service;

import com.touristattraction.entity.SubscriptionPlan;
import com.touristattraction.entity.UserSubscription;
import java.util.List;
import java.util.Map;

/**
 * 订阅服务 - C端增值服务
 */
public interface SubscriptionService {

    /**
     * 获取所有可用套餐
     */
    List<SubscriptionPlan> getAvailablePlans();

    /**
     * 获取套餐详情
     */
    SubscriptionPlan getPlan(String planCode);

    /**
     * 获取用户当前订阅
     */
    UserSubscription getUserSubscription(Long userId);

    /**
     * 检查用户是否有权使用某功能
     * @param feature 功能代码（如: ai_chat, trip_generate, pdf_export）
     * @return 是否有权使用
     */
    boolean checkFeatureAccess(Long userId, String feature);

    /**
     * 增加配额使用量
     */
    void incrementUsage(Long userId, String featureType, int amount);

    /**
     * 记录一次功能调用到 ai_logs，便于统计与审计。
     * @param functionName 日志中的功能模块名，如 "AI导游"、"行程生成"
     */
    void recordUsage(Long userId, String functionName);

    /**
     * 创建订阅
     */
    UserSubscription createSubscription(Long userId, String planCode, String paymentMethod);

    /**
     * 取消订阅
     */
    void cancelSubscription(Long userId);

    /**
     * 获取订阅统计
     */
    Map<String, Object> getSubscriptionStatistics();

    /**
     * 获取用户订阅历史
     */
    List<UserSubscription> getSubscriptionHistory(Long userId);
}
