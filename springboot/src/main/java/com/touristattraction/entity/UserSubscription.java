package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户订阅实体
 * 记录用户的付费订阅信息
 */
@Data
public class UserSubscription {

    private Long id;
    private Long userId;
    private Long planId;
    private String planCode;         // 冗余存储套餐代码
    private String status;           // 状态: active, expired, cancelled, suspended
    private Integer aiUsed;          // 已使用AI配额
    private Integer tripUsed;        // 已使用行程配额
    private Integer travelogueUsed;  // 已使用游记配额
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime nextBillingDate;
    private String paymentMethod;    // 支付方式
    private String paymentId;        // 支付订单ID

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
