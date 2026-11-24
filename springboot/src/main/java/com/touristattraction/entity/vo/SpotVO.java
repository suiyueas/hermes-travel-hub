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
    private Integer suggestedDuration;
    private Integer seasonalWeight;
    private LocalDateTime createdAt;

    /**
     * 高亮片段（搜索结果中匹配关键词前后的内容，含 <em> 标签）
     */
    private String highlight;
}
