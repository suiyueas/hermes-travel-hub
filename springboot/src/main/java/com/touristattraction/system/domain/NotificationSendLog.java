package com.touristattraction.system.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class NotificationSendLog {
    private Long id;
    private Long taskId;
    private Long userId;
    private Long notificationId;
    private String channel;
    private Integer status;
    private String errorMsg;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
}
