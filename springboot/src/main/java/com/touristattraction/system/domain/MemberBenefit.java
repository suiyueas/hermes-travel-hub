package com.touristattraction.system.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员权益配置实体 — 对应 member_benefits 表
 */
@Data
public class MemberBenefit {

    private Long id;
    private String benefitCode;      // 权益代码
    private String benefitName;      // 权益名称
    private String benefitType;      // AI_SERVICE/CONTENT/COUPON/LIFESTYLE
    private String description;      // 权益描述
    private String icon;             // 权益图标
    private Integer isActive;        // 是否启用
    private LocalDateTime createdAt;
}
