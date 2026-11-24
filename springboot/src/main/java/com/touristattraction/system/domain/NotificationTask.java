package com.touristattraction.system.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class NotificationTask {
    private Long id;
    private String taskName;
    private String title;
    private String content;
    private String notificationType;
    private String priority;
    private String targetType;
    private String targetCondition;
    private Integer targetCount;
    private String jumpUrl;
    private String jumpType;
    private String sendChannel;
    private LocalDateTime scheduledAt;
    private Integer status;
    private Integer sentCount;
    private Integer readCount;
    private Double readRate;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
    private LocalDateTime updatedAt;
}
