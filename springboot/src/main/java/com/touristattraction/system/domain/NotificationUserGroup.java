package com.touristattraction.system.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class NotificationUserGroup {
    private Long id;
    private String groupName;
    private String groupCode;
    private String description;
    private String conditionConfig;
    private Integer userCount;
    private Integer isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
