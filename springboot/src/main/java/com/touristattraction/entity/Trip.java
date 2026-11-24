package com.touristattraction.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 行程实体 — 对应 trips 表
 */
@Data
public class Trip {

    private Long id;
    private Long userId;
    private String title;
    private LocalDate startDate;
    private Integer days;
    private String planData;        // 每日行程 JSON
    private BigDecimal budgetTotal;
    private String budgetDetail;    // 预算分配 JSON
    private String weatherData;     // 天气信息 JSON
    private String status;          // DRAFT / PUBLISHED
    private Long parentTripId;       // 父行程ID（版本链）
    private Long conversationId;     // 关联会话ID
    private String adjustInstruction; // 微调指令
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String coverImage;       // 非数据库列：取自行程内第一个景点的封面图
}
