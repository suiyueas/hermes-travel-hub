package com.touristattraction.entity.vo;

import com.touristattraction.entity.ChatMessage;
import com.touristattraction.entity.Trip;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话详情 VO
 */
@Data
public class SessionDetailVO {

    private Long id;
    private String type;                    // RECOMMEND / TRIP
    private String title;
    private Long tripId;
    private List<ChatMessage> messages;     // 消息列表（RECOMMEND类型）
    private Trip currentTrip;               // 当前行程（TRIP类型）
    private List<Trip> tripVersions;         // 行程版本链（TRIP类型）
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
