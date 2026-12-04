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
     * 获取用户当前额度使用快照（只读），供会员中心展示"已用/剩余"，让权益限制对用户透明。
     *
     * 有付费订阅时按订阅套餐额度核算；无订阅时按会员等级权益配额，
     * 已用量以 ai_logs 当日真实调用为准，与配额拦截逻辑完全一致。
     *
     * @return 按功能代码分组：{@code limit}(-1 为不限)、used、remaining、unlimited
     */
    Map<String, Object> getQuotaUsage(Long userId);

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