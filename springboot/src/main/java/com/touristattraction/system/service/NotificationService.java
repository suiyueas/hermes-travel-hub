package com.touristattraction.system.service;

import com.touristattraction.system.domain.Notification;
import com.touristattraction.system.domain.UserNotificationSetting;

import java.util.List;
import java.util.Map;

/**
 * 通知服务接口
 */
public interface NotificationService {

    /**
     * 发送通知
     * @return 通知ID
     */
    Long sendNotification(Long userId, String type, String title, String content, 
                          String jumpUrl, String jumpTarget, String sourceId, String sourceType);

    /**
     * 发送桌面通知
     */
    void sendDesktopNotification(Long userId, String type, String title, String content, 
                                 String jumpUrl, String sourceId, String sourceType);

    /**
     * 获取用户通知列表
     */
    List<Notification> getUserNotifications(Long userId, int pageNum, int pageSize);

    /**
     * 获取用户通知列表（按类型筛选）
     */
    List<Notification> getUserNotificationsByType(Long userId, String type, int pageNum, int pageSize);

    /**
     * 获取用户未读通知列表
     */
    List<Notification> getUnreadNotifications(Long userId, int pageNum, int pageSize);

    /**
     * 获取用户未读通知数量
     */
    int getUnreadCount(Long userId);

    /**
     * 获取用户各类型未读通知数量
     */
    Map<String, Integer> getUnreadCountByType(Long userId);

    /**
     * 标记通知为已读
     */
    void markAsRead(Long notificationId, Long userId);

    /**
     * 标记所有通知为已读
     */
    void markAllAsRead(Long userId);

    /**
     * 删除通知
     */
    void deleteNotification(Long notificationId, Long userId);

    /**
     * 获取用户通知设置
     */
    UserNotificationSetting getNotificationSettings(Long userId);

    /**
     * 更新用户通知设置
     */
    void updateNotificationSettings(Long userId, UserNotificationSetting settings);

    /**
     * 初始化用户通知设置
     */
    void initNotificationSettings(Long userId);
}
