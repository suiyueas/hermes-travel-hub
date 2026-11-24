package com.touristattraction.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话列表项 VO
 */
@Data
public class SessionListVO {

    private Long id;
    private String type;            // RECOMMEND / TRIP
    private String title;           // 会话标题
    private Long tripId;            // 关联行程ID
    private Long messageCount;      // 消息数量
    private String lastMessage;     // 最后一条消息摘要
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
