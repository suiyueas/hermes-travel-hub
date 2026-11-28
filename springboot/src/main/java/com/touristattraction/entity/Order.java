package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体 — 对应 orders 表
 */
@Data
public class Order {

    private Long id;
    private String orderNo;
    private Long userId;
    private Long merchantId;
    /** subscription / ticket / hotel / restaurant */
    private String orderType;
    private String productName;
    private BigDecimal amount;
    private BigDecimal commissionAmount;
    /** pending / paid / completed / cancelled / refunded */
    private String status;
    private String paymentMethod;
    private String paymentId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime paidAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime completedAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
