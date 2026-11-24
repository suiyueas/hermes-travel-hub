package com.touristattraction.controller;

import com.touristattraction.entity.Review;
import com.touristattraction.entity.ReviewReply;
import com.touristattraction.entity.dto.ReviewAuditDTO;
import com.touristattraction.entity.dto.ReviewReplyDTO;
import com.touristattraction.entity.vo.ReviewStatsVO;
import com.touristattraction.service.ReviewService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.AdminSecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端 — 评价管理
 */
@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    /**
     * 评价列表（支持关键词/状态/景点筛选+分页）
     */
    @GetMapping
    public Result<PageResult<Review>> listReviews(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long spotId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(reviewService.getAdminReviews(keyword, status, spotId, pageNum, pageSize));
    }

    /**
     * 评价统计
     */
    @GetMapping("/stats")
    public Result<ReviewStatsVO> getStats() {
        return Result.success(reviewService.getStats());
    }

    /**
     * 审核评价（通过/驳回）
     */
    @PutMapping("/{id}/audit")
    public Result<Void> auditReview(@PathVariable Long id, @Valid @RequestBody ReviewAuditDTO dto) {
        reviewService.auditReview(id, dto);
        return Result.success();
    }

    /**
     * 管理员回复
     */
    @PostMapping("/{id}/reply")
    public Result<ReviewReply> adminReply(@PathVariable Long id, @Valid @RequestBody ReviewReplyDTO dto) {
        dto.setReviewId(id);
        return Result.success(reviewService.adminReply(AdminSecurityUtil.getCurrentAdminId(), dto));
    }

    /**
     * 软删除评价
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteReview(@PathVariable Long id) {
        reviewService.adminDeleteReview(id);
        return Result.success();
    }

    /**
     * 导出评价（CSV）
     */
    @GetMapping("/export")
    public Result<String> exportReviews(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long spotId) {
        return Result.success(reviewService.exportReviews(keyword, status, spotId));
    }
}