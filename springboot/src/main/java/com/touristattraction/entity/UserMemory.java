package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户旅行记忆实体 - 承载情景记忆
 */
@Data
public class UserMemory {

    private Long id;
    private Long userId;
    private String memoryType;      // preference, experience, interest, habit
    private String category;        // spot, food, culture, travel_style, budget, season
    private Long entityId;          // 关联实体ID
    private String entityName;      // 实体名称快照
    private String memoryKey;       // 记忆键（如: 喜欢水乡）
    private String memoryValue;     // 记忆值
    private Double confidence;      // 置信度 0-1
    private String source;          // behavior, explicit, ai_infer
    private Integer strength;       // 记忆强度
    private LocalDateTime lastAccessedAt;
    private LocalDateTime expiresAt;
    private String metadata;        // JSON扩展数据

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
