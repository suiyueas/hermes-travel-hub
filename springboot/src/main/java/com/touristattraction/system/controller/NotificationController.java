package com.touristattraction.system.controller;

import com.touristattraction.system.domain.Notification;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.domain.UserNotificationSetting;
import com.touristattraction.system.service.NotificationService;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通知控制器 - 用户端
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 获取通知列表
     */
    @GetMapping
    public Result<Map<String, Object>> getNotifications(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean unread) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        List<Notification> notifications;
        int total;
        
        if (unread != null && unread) {
            notifications = notificationService.getUnreadNotifications(userId, pageNum, pageSize);
            total = notificationService.getUnreadCount(userId);
        } else if (type != null && !type.isEmpty()) {
            notifications = notificationService.getUserNotificationsByType(userId, type, pageNum, pageSize);
            total = notificationService.getUnreadCount(userId);
        } else {
            notifications = notificationService.getUserNotifications(userId, pageNum, pageSize);
            total = notificationService.getUnreadCount(userId);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", notifications);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        
        return Result.success(result);
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Object>> getUnreadCount() {
        Long userId = SecurityUtil.getCurrentUserId();
        int count = notificationService.getUnreadCount(userId);
        Map<String, Integer> countByType = notificationService.getUnreadCountByType(userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        result.put("countByType", countByType);
        
        return Result.success(result);
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        notificationService.markAsRead(id, userId);
        return Result.success();
    }

    /**
     * 标记所有通知为已读
     */
    @PutMapping("/read-all")
    public Result<Void> markAllAsRead() {
        Long userId = SecurityUtil.getCurrentUserId();
        notificationService.markAllAsRead(userId);
        return Result.success();
    }

    /**
     * 删除通知
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteNotification(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        notificationService.deleteNotification(id, userId);
        return Result.success();
    }

    /**
     * 获取通知设置
     */
    @GetMapping("/settings")
    public Result<UserNotificationSetting> getSettings() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(notificationService.getNotificationSettings(userId));
    }

    /**
     * 更新通知设置
     */
    @PutMapping("/settings")
    public Result<Void> updateSettings(@RequestBody UserNotificationSetting settings) {
        Long userId = SecurityUtil.getCurrentUserId();
        notificationService.updateNotificationSettings(userId, settings);
        return Result.success();
    }
}
