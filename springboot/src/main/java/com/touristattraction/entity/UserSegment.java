package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户分群实体
 * 根据用户行为进行分群，用于精细化运营
 */
@Data
public class UserSegment {

    private Long id;
    private String segmentCode;      // 分群代码（如: new_user, active_user, dormant_user）
    private String segmentName;      // 分群名称
    private String description;      // 分群描述
    private String criteria;         // 分群条件（JSON）
    private String strategy;         // 运营策略（JSON）
    private Integer userCount;       // 当前用户数
    private Boolean isActive;        // 是否激活
    private Integer sortOrder;       // 排序序号

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
