package com.touristattraction.controller;

import com.touristattraction.entity.Review;
import com.touristattraction.entity.dto.ReviewDTO;
import com.touristattraction.entity.vo.ReviewStatsVO;
import com.touristattraction.entity.vo.ReviewSummaryVO;
import com.touristattraction.service.ReviewService;
import com.touristattraction.service.ReviewSummaryService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 通用内容评价控制器 —— spot / food / culture 共用
 * 解决美食/文化详情页误用景点评价接口的问题
 */
@Tag(name = "通用评价", description = "景点/美食/文化内容评价")
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ContentReviewController {

    private final ReviewService reviewService;
    private final ReviewSummaryService reviewSummaryService;

    @Operation(summary = "获取内容评价列表")
    @GetMapping
    public Result<PageResult<Review>> getReviews(
            @RequestParam(defaultValue = "spot") String contentType,
            @RequestParam Long contentId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean hasImage) {
        return Result.success(reviewService.getReviewsByContent(
                contentType, contentId, pageNum, pageSize, sort, rating, hasImage));
    }

    @Operation(summary = "发表内容评价")
    @PostMapping
    public Result<Review> addReview(@RequestParam(defaultValue = "spot") String contentType,
                                    @RequestParam Long contentId,
                                    @Valid @RequestBody ReviewDTO dto) {
        return Result.success(reviewService.addContentReview(
                SecurityUtil.getCurrentUserId(), contentType, contentId, dto));
    }

    @Operation(summary = "获取「大家说」点评摘要（带 5 分钟缓存）")
    @GetMapping("/summary")
    public Result<ReviewSummaryVO> getSummary(@RequestParam(defaultValue = "spot") String contentType,
                                              @RequestParam Long contentId) {
        return Result.success(reviewSummaryService.getSummary(contentType, contentId));
    }

    @Operation(summary = "获取内容评价统计")
    @GetMapping("/stats")
    public Result<ReviewStatsVO> getStats(@RequestParam(defaultValue = "spot") String contentType,
                                          @RequestParam Long contentId) {
        return Result.success(reviewService.getContentStats(contentType, contentId));
    }
}
