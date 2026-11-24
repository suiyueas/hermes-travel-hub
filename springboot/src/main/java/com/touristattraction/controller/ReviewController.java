package com.touristattraction.controller;

import com.touristattraction.entity.Review;
import com.touristattraction.entity.ReviewReply;
import com.touristattraction.entity.dto.ReviewDTO;
import com.touristattraction.entity.dto.ReviewReplyDTO;
import com.touristattraction.entity.vo.ReviewStatsVO;
import com.touristattraction.service.ReviewService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 评价控制器（用户端）
 */
@RestController
@RequestMapping("/api/spots/{spotId}/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public Result<PageResult<Review>> getReviews(
            @PathVariable Long spotId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean hasImage) {
        return Result.success(reviewService.getReviewsBySpotId(spotId, pageNum, pageSize, sort, rating, hasImage));
    }

    @PostMapping
    public Result<Review> addReview(@PathVariable Long spotId,
                                     @Valid @RequestBody ReviewDTO dto) {
        dto.setSpotId(spotId);
        return Result.success(reviewService.addReview(SecurityUtil.getCurrentUserId(), dto));
    }

    @PostMapping("/{id}/like")
    public Result<Void> toggleLike(@PathVariable Long id) {
        reviewService.toggleLike(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteReview(@PathVariable Long id) {
        reviewService.deleteReview(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    @GetMapping("/highlights")
    public Result<List<Review>> getHighlights(
            @PathVariable Long spotId,
            @RequestParam(defaultValue = "3") Integer limit) {
        return Result.success(reviewService.getHighlights(spotId, limit));
    }

    @PostMapping("/{id}/replies")
    public Result<ReviewReply> addReply(@PathVariable Long id,
                                         @Valid @RequestBody ReviewReplyDTO dto) {
        dto.setReviewId(id);
        return Result.success(reviewService.addReply(SecurityUtil.getCurrentUserId(), dto));
    }

    @GetMapping("/{id}/replies")
    public Result<PageResult<ReviewReply>> getReplies(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(reviewService.getReplies(id, pageNum, pageSize));
    }

    @GetMapping("/stats")
    public Result<ReviewStatsVO> getStats(@PathVariable Long spotId) {
        return Result.success(reviewService.getSpotStats(spotId));
    }
}
