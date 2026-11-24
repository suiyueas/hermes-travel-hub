package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息实体 — 对应 chat_messages 表
 */
@Data
public class ChatMessage {

    private Long id;
    private Long conversationId;
    private String role;          // user / assistant / system
    private String content;
    private String metadata;      // JSON，附加元数据(推荐景点结果等)
    private LocalDateTime createdAt;
}
