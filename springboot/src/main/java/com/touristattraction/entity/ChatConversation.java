package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话实体 — 对应 chat_conversations 表
 */
@Data
public class ChatConversation {

    private Long id;
    private Long userId;
    private String type;          // RECOMMEND / TRIP
    private String title;         // 会话标题(自动提取首条消息摘要)
    private Long tripId;          // 关联的行程ID(TRIP类型)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
