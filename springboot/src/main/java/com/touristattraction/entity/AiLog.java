package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 调用日志 — 对应 ai_logs 表
 */
@Data
public class AiLog {

    private Long id;
    private Long userId;
    private String function;       // 功能模块
    private String model;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer latencyMs;
    private Boolean success;
    private String requestSummary;
    private String responseSummary;
    private Integer userFeedback;  // -1=踩 0=无 1=赞
    private LocalDateTime createdAt;
}
