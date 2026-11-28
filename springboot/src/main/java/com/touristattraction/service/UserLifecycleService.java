package com.touristattraction.service;

import com.touristattraction.entity.UserSegment;
import com.touristattraction.entity.UserLifecycleEvent;
import java.util.List;
import java.util.Map;

/**
 * 用户分群与生命周期管理服务
 */
public interface UserLifecycleService {

    /**
     * 获取所有激活的用户分群
     */
    List<UserSegment> getActiveSegments();

    /**
     * 根据用户ID获取用户所属分群
     */
    List<UserSegment> getUserSegments(Long userId);

    /**
     * 计算用户所属分群
     */
    List<String> calculateUserSegments(Long userId);

    /**
     * 记录用户生命周期事件
     */
    void recordEvent(Long userId, String eventType, Map<String, Object> eventData);

    /**
     * 获取用户生命周期事件
     */
    List<UserLifecycleEvent> getUserEvents(Long userId, int limit);

    /**
     * 检测流失风险用户
     */
    List<Long> detectChurnRiskUsers(int daysSinceLastLogin);

    /**
     * 检测可激活用户
     */
    List<Long> detectReactivatableUsers();

    /**
     * 查询今日签到状态与连签天数
     */
    Map<String, Object> getCheckinStatus(Long userId);

    /**
     * 每日签到，发放连签积分并返回升级信息
     */
    Map<String, Object> checkin(Long userId);

    /**
     * 执行用户分群统计
     */
    Map<String, Object> getSegmentStatistics();

    /**
     * 更新用户分群用户数
     */
    void updateSegmentUserCounts();
}
