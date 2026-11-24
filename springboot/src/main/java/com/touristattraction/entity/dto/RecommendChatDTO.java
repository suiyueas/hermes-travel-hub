package com.touristattraction.entity.dto;

import lombok.Data;

/**
 * 对话式推荐请求
 */
@Data
public class RecommendChatDTO {

    private String message;        // 用户消息
    private String conversationId; // 会话 ID（多轮对话）
}
