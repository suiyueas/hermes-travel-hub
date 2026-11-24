package com.touristattraction.system.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员等级配置实体 — 对应 member_levels 表
 */
@Data
public class MemberLevel {

    private Long id;
    private String levelCode;        // NORMAL/SILVER/GOLD/PLATINUM/BLACK
    private String levelName;        // 普通/银卡/金卡/白金/黑卡
    private Integer levelOrder;      // 排序号 0-4
    private Integer minPoints;       // 最低积分门槛
    private BigDecimal pointMultiplier; // 积分倍率
    private BigDecimal discountRate;    // 折扣率
    private String icon;             // 等级图标
    private String color;            // 等级颜色
    private String description;      // 等级描述
    private Integer isActive;        // 是否启用
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
