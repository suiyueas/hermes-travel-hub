package com.touristattraction.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 消费记录实体 — 对应 expenses 表
 */
@Data
public class Expense {

    private Long id;
    private Long tripId;
    private Long userId;
    private Integer dayIndex;
    private String category;    // transport / food / tickets / accommodation / shopping / other
    private BigDecimal amount;
    private String description;
    private LocalDateTime createdAt;
}
