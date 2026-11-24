package com.touristattraction.system.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户积分日志实体 — 对应 user_points_log 表
 */
@Data
public class UserPointsLog {

    private Long id;
    private Long userId;             // 用户ID
    private Integer points;          // 积分变动, 正数增加负数扣减
    private String sourceType;       // CONSUMPTION/TASK/EVENT/ADMIN
    private String sourceId;         // 关联业务ID
    private String description;      // 变动描述
    private LocalDateTime createdAt;
}
