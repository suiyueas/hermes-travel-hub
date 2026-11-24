package com.touristattraction.system.domain;

import lombok.Data;

/**
 * 等级权益关联实体 — 对应 level_benefits 表
 */
@Data
public class LevelBenefit {

    private Long id;
    private Long levelId;            // 等级ID
    private Long benefitId;          // 权益ID
    private Integer benefitLimit;    // 权益限制次数, -1表示不限制
    private String benefitValue;     // 权益值

    // 关联查询用
    private MemberLevel memberLevel;
    private MemberBenefit memberBenefit;
}
