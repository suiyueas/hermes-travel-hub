package com.touristattraction.entity.vo;

import lombok.Data;

import java.util.List;

/**
 * 全站搜索结果VO
 */
@Data
public class SearchResultVO {
    
    /**
     * 搜索关键词
     */
    private String keyword;
    
    /**
     * 景点结果
     */
    private List<SpotVO> spots;
    
    /**
     * 美食结果
     */
    private List<FoodVO> foods;
    
    /**
     * 文化结果
     */
    private List<CultureVO> cultures;
    
    /**
     * 游记结果
     */
    private List<TravelogueVO> travelogues;
    
    /**
     * 总结果数
     */
    private Integer totalCount;

    /**
     * 当前页码（从1开始）
     */
    private Integer page;

    /**
     * 每页大小
     */
    private Integer size;

    /**
     * 总页数
     */
    private Integer totalPages;

    /**
     * AI 辅助搜索的解读文案（仅 AI 搜索时返回）
     */
    private String aiExplanation;

    /**
     * 是否由 AI 辅助搜索生成
     */
    private Boolean aiGenerated;
}
