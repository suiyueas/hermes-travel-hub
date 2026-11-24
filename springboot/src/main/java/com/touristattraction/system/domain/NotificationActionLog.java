package com.touristattraction.system.domain;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 通知操作日志实体 — 对应 notification_action_logs 表
 */
@Data
public class NotificationActionLog {

    private Long id;
    private Long notificationId;    // 用户通知ID
    private Long userId;            // 操作用户ID
    private String actionType;      // 操作类型: read/delete/batch_read/restore
    private LocalDateTime actionTime; // 操作时间
    private String ipAddress;       // 操作IP
}
