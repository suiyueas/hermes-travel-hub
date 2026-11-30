package com.touristattraction.entity.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 景点详情响应
 */
@Data
public class SpotVO {

    private Long id;
    private String name;
    private String province;
    private String city;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String tags;
    private BigDecimal rating;
    private Integer reviewCount;   // 评价数
    private String openingHours;
    private BigDecimal ticketPrice;
    private List<String> images;
    private String summary;
    /** 结构化详细介绍 JSON：[{title, body}] */
    private String detail;
    private Integer suggestedDuration;
    private Integer seasonalWeight;
    private LocalDateTime createdAt;

    // 预测拥挤指数（0-100）与文案，基于近 30 天点评/游记时间戳 + 节假日规则估算，非实时人流
    private Integer crowdIndex;
    private String crowdLabel;

    /**
     * 高亮片段（搜索结果中匹配关键词前后的内容，含 <em> 标签）
     */
    private String highlight;
}
