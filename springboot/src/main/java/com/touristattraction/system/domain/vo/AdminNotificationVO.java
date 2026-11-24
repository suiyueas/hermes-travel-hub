package com.touristattraction.system.domain.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 管理员视角的用户通知视图对象
 * 包含通知详情 + 用户信息 + 来源任务信息
 */
@Data
public class AdminNotificationVO {

    // 通知字段
    private Long id;
    private Long userId;
    private String notificationType;
    private String priority;
    private String title;
    private String content;
    private String jumpUrl;
    private String jumpTarget;
    private Integer isRead;
    private Integer isHandled;
    private Integer isActive;
    private LocalDateTime readAt;
    private String sourceId;
    private String sourceType;
    private LocalDateTime createdAt;

    // 用户信息
    private String username;
    private String email;
    private Integer memberLevel;
    private String memberLevelName;

    // 来源任务信息（通过send_logs关联）
    private Long taskId;
    private String taskName;
}
