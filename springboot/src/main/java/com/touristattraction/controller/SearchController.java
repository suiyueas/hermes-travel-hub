package com.touristattraction.controller;

import com.touristattraction.entity.vo.SearchResultVO;
import com.touristattraction.entity.vo.SearchSuggestionVO;
import com.touristattraction.service.SearchService;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 全站搜索控制器
 */
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    /**
     * 全站搜索（支持分页、类型过滤、拼音匹配、高亮）
     * @param q 搜索关键词
     * @param page 页码（从1开始），默认1
     * @param size 每页大小，默认10
     * @param type 类型过滤（可选：spot/food/culture/travelogue）
     */
    @GetMapping
    public Result<SearchResultVO> globalSearch(
            @RequestParam("q") String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String type) {
        return Result.success(searchService.globalSearch(keyword, page, size, type));
    }

    /**
     * 搜索联想建议（实时输入提示）
     * @param keyword 输入关键词
     * @param limit 建议数量限制，默认8
     */
    @GetMapping("/suggestions")
    public Result<List<SearchSuggestionVO>> getSuggestions(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "8") Integer limit) {
        return Result.success(searchService.getSuggestions(keyword, limit));
    }

    /**
     * AI 辅助搜索（无结果时触发，理解用户意图后重新查询）
     * @param q 用户原始输入
     */
    @PostMapping("/ai")
    public Result<SearchResultVO> aiSearch(@RequestParam("q") String query) {
        return Result.success(searchService.aiSearch(query));
    }
}
