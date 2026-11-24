package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户生命周期事件实体
 * 记录用户的关键行为事件，用于分群和策略触发
 */
@Data
public class UserLifecycleEvent {

    private Long id;
    private Long userId;
    private String eventType;        // 事件类型: register, login, first_trip, complete_trip, churn_risk, reactivate
    private String eventData;        // 事件数据（JSON）
    private String segmentCode;      // 触发的分群代码
    private String action;           // 执行的动作（如: send_notification, offer_discount）
    private Boolean isProcessed;     // 是否已处理
    private String result;           // 处理结果

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
