package com.touristattraction.service;

import com.touristattraction.entity.vo.SearchResultVO;
import com.touristattraction.entity.vo.SearchSuggestionVO;

import java.util.List;

/**
 * 全站搜索服务接口
 */
public interface SearchService {

    /**
     * 全站搜索（支持分页、类型过滤、拼音匹配、高亮）
     * @param keyword 搜索关键词
     * @param page 页码（从1开始）
     * @param size 每页大小
     * @param type 类型过滤（可选：spot/food/culture/travelogue）
     * @return 搜索结果
     */
    SearchResultVO globalSearch(String keyword, Integer page, Integer size, String type);

    /**
     * 搜索联想建议（实时输入提示）
     * @param keyword 输入关键词
     * @param limit 建议数量限制
     * @return 联想建议列表
     */
    List<SearchSuggestionVO> getSuggestions(String keyword, Integer limit);

    /**
     * AI 辅助搜索（无结果时触发，理解用户意图后重新查询）
     * @param query 用户原始输入
     * @return 搜索结果（含 AI 解读文案）
     */
    SearchResultVO aiSearch(String query);
}
