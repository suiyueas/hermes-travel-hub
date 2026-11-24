package com.touristattraction.entity.vo;

import lombok.Data;

import java.util.List;

/**
 * AI 搜索意图解析结果
 */
@Data
public class SearchIntentVO {

    /**
     * 意图类型：spot_search / food_search / culture_search / travelogue_search / mixed
     */
    private String intent;

    /**
     * 提取的关键词数组
     */
    private List<String> keywords;

    /**
     * 推测的目标城市
     */
    private String city;

    /**
     * 推测的偏好标签
     */
    private List<String> tags;

    /**
     * AI 对用户需求的理解说明
     */
    private String explanation;
}
