package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户旅行画像实体 - 长期兴趣画像
 */
@Data
public class UserTravelProfile {

    private Long id;
    private Long userId;
    private String preferredStyles;     // JSON: 偏好旅行风格
    private String preferredSeasons;    // JSON: 偏好出行季节
    private String preferredBudgetLevel; // budget/medium/luxury
    private String preferredPace;       // fast/moderate/relaxed
    private String visitedCities;       // JSON: 已访问城市列表
    private String visitedSpotTypes;    // JSON: 已体验景点类型
    private Integer totalTrips;
    private Integer totalDays;
    private Double avgDailySpend;
    private String interestChanges;     // JSON: 兴趣变化轨迹
    private String personalityTags;     // JSON: 性格标签

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
