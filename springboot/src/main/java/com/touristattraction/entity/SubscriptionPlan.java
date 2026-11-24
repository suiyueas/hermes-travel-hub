package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * 付费套餐实体
 * C端增值服务：专家级行程定制、无限制AI调用、去水印PDF导出等
 */
@Data
public class SubscriptionPlan {

    private Long id;
    private String planCode;         // 套餐代码（如: free, basic, pro, enterprise）
    private String planName;         // 套餐名称
    private String description;      // 套餐描述
    private BigDecimal price;        // 价格（月）
    private BigDecimal annualPrice;  // 年费
    private Integer aiQuota;         // AI调用配额（-1为无限制）
    private Integer tripQuota;       // 行程规划配额
    private Integer travelogueQuota; // 游记生成配额
    private Boolean hasWatermark;    // 是否有水印
    private Boolean hasPdfExport;    // 是否支持PDF导出
    private Boolean hasPrioritySupport; // 是否有优先客服
    private Boolean hasExpertConsult;   // 是否有专家咨询
    private String features;         // 特性列表（JSON）
    private Boolean isActive;        // 是否激活
    private Integer sortOrder;       // 排序序号

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
