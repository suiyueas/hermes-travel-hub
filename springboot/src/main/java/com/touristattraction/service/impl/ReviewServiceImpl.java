package com.touristattraction.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Favorite;
import com.touristattraction.entity.Review;
import com.touristattraction.entity.ReviewLike;
import com.touristattraction.entity.ReviewReply;
import com.touristattraction.entity.Trip;
import com.touristattraction.entity.dto.ReviewAuditDTO;
import com.touristattraction.entity.dto.ReviewDTO;
import com.touristattraction.entity.dto.ReviewReplyDTO;
import com.touristattraction.entity.vo.ReviewStatsVO;
import com.touristattraction.mapper.ReviewLikeMapper;
import com.touristattraction.mapper.FavoriteMapper;
import com.touristattraction.mapper.ReviewMapper;
import com.touristattraction.mapper.ReviewReplyMapper;
import com.touristattraction.mapper.TripMapper;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.mapper.FoodMapper;
import com.touristattraction.mapper.CultureMapper;
import com.touristattraction.service.ReviewService;
import com.touristattraction.service.ReviewSummaryService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.service.MemberService;
import com.touristattraction.system.utils.SensitiveWordUtil;
import com.touristattraction.system.utils.SecurityUtil;
import com.touristattraction.system.utils.HtmlSanitizer;
import com.touristattraction.system.utils.ImageListValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 评价服务实现
 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final ReviewLikeMapper reviewLikeMapper;
    private final ReviewReplyMapper reviewReplyMapper;
    private final SpotMapper spotMapper;
    private final FoodMapper foodMapper;
    private final CultureMapper cultureMapper;
    private final ReviewSummaryService reviewSummaryService;
    private final MemberService memberService;
    private final FavoriteMapper favoriteMapper;
    private final TripMapper tripMapper;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public PageResult<Review> getReviewsBySpotId(Long spotId, Integer pageNum, Integer pageSize,
                                                  String sort, Integer rating, Boolean hasImage) {
        long total;
        List<Review> reviews;
        int offset = (pageNum - 1) * pageSize;
        String sortOrder = "highest".equals(sort) ? "highest" : "newest";

        if (Boolean.TRUE.equals(hasImage)) {
            total = reviewMapper.countWithImages(spotId);
            reviews = reviewMapper.findWithImages(spotId, offset, pageSize, sortOrder);
        } else if (rating != null) {
            reviews = reviewMapper.findBySpotIdAndRating(spotId, rating, offset, pageSize, sortOrder);
            total = reviews.size();
        } else {
            total = reviewMapper.countBySpotId(spotId);
            reviews = reviewMapper.findBySpotId(spotId, offset, pageSize, sortOrder);
        }

        // 注入 isLiked 状态
        Long currentUserId = SecurityUtil.getCurrentUserId();
        if (currentUserId != null && !reviews.isEmpty()) {
            List<Long> reviewIds = reviews.stream().map(Review::getId).collect(java.util.stream.Collectors.toList());
            java.util.Set<Long> likedIds = new java.util.HashSet<>(reviewLikeMapper.findLikedReviewIds(currentUserId, reviewIds));
            reviews.forEach(r -> r.setIsLiked(likedIds.contains(r.getId())));
        }

        maskAnonymous(reviews);
        return new PageResult<>(total, reviews, pageNum, pageSize);
    }

    @Override
    @Transactional
    public Review addReview(Long userId, ReviewDTO dto) {
        if (spotMapper.findById(dto.getSpotId()) == null) {
            throw new BusinessException(404, "景点不存在");
        }
        checkReviewEligibility(userId, "spot", dto.getSpotId(), dto.getContent());
        Review review = new Review();
        review.setSpotId(dto.getSpotId());
        review.setContentType("spot");
        review.setContentId(dto.getSpotId());
        review.setUserId(userId);
        review.setIsAnonymous(Boolean.TRUE.equals(dto.getIsAnonymous()));
        review.setRating(dto.getRating());
        review.setTitle(dto.getTitle());
        review.setContent(HtmlSanitizer.plain(dto.getContent()));
        review.setImages(ImageListValidator.validate(dto.getImages()));
        reviewMapper.insert(review);
        if (userId != null) {
            memberService.awardTaskOnce(userId, 15, "review:" + review.getId(), "发表点评 +15 积分");
        }
        return reviewMapper.findById(review.getId());
    }

    @Override
    @Transactional
    public void toggleLike(Long userId, Long reviewId) {
        ReviewLike existing = reviewLikeMapper.findByReviewAndUser(reviewId, userId);
        if (existing != null) {
            reviewLikeMapper.deleteByReviewAndUser(reviewId, userId);
            reviewMapper.decrementLikes(reviewId);
        } else {
            ReviewLike like = new ReviewLike();
            like.setReviewId(reviewId);
            like.setUserId(userId);
            reviewLikeMapper.insert(like);
            reviewMapper.incrementLikes(reviewId);
        }
    }

    @Override
    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = reviewMapper.findById(reviewId);
        if (review == null) {
            throw new BusinessException(404, "评价不存在");
        }
        if (!review.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权删除他人评价");
        }
        reviewMapper.softDelete(reviewId);
    }

    @Override
    public List<Review> getHighlights(Long spotId, Integer limit) {
        return reviewMapper.findHighlights(spotId, limit);
    }

    @Override
    @Transactional
    public ReviewReply addReply(Long userId, ReviewReplyDTO dto) {
        Review review = reviewMapper.findById(dto.getReviewId());
        if (review == null) {
            throw new BusinessException(404, "评价不存在");
        }
        ReviewReply reply = new ReviewReply();
        reply.setReviewId(dto.getReviewId());
        reply.setUserId(userId);
        reply.setContent(HtmlSanitizer.plain(dto.getContent()));
        reply.setIsAdmin(false);
        reviewReplyMapper.insert(reply);
        reviewMapper.updateReplyCount(dto.getReviewId(), 1);
        return reviewReplyMapper.findById(reply.getId());
    }

    @Override
    public PageResult<ReviewReply> getReplies(Long reviewId, Integer pageNum, Integer pageSize) {
        long total = reviewReplyMapper.countByReviewId(reviewId);
        int offset = (pageNum - 1) * pageSize;
        List<ReviewReply> replies = reviewReplyMapper.findByReviewId(reviewId, offset, pageSize);
        return new PageResult<>(total, replies, pageNum, pageSize);
    }

    @Override
    public PageResult<Review> getAdminReviews(String keyword, Integer status, Long spotId,
                                               Integer pageNum, Integer pageSize) {
        long total = reviewMapper.countAdminList(keyword, status, spotId);
        int offset = (pageNum - 1) * pageSize;
        List<Review> reviews = reviewMapper.findAdminList(keyword, status, spotId, offset, pageSize);
        return new PageResult<>(total, reviews, pageNum, pageSize);
    }

    @Override
    @Transactional
    public void auditReview(Long reviewId, ReviewAuditDTO dto) {
        Review review = reviewMapper.findById(reviewId);
        if (review == null) {
            throw new BusinessException(404, "评价不存在");
        }
        reviewMapper.updateStatus(reviewId, dto.getStatus(), dto.getRejectReason());

        if (dto.getStatus() == 1) {
            updateSpotRating(review.getSpotId());
            // 审核通过后异步刷新「大家说」摘要，避免阻塞审核操作
            String type = normalizeContentType(review.getContentType());
            Long contentId = review.getContentId() != null ? review.getContentId() : review.getSpotId();
            if (contentId != null) {
                reviewSummaryService.refreshAsync(type, contentId);
            }
        }
    }

    @Override
    @Transactional
    public ReviewReply adminReply(Long adminUserId, ReviewReplyDTO dto) {
        Review review = reviewMapper.findById(dto.getReviewId());
        if (review == null) {
            throw new BusinessException(404, "评价不存在");
        }
        ReviewReply reply = new ReviewReply();
        reply.setReviewId(dto.getReviewId());
        reply.setUserId(null);   // 管理员回复不关联 users 表（独立账号体系）
        reply.setContent(HtmlSanitizer.plain(dto.getContent()));
        reply.setIsAdmin(true);
        reviewReplyMapper.insert(reply);
        reviewMapper.updateReplyCount(dto.getReviewId(), 1);
        return reviewReplyMapper.findById(reply.getId());
    }

    @Override
    @Transactional
    public void adminDeleteReview(Long reviewId) {
        Review review = reviewMapper.findById(reviewId);
        if (review == null) {
            throw new BusinessException(404, "评价不存在");
        }
        reviewMapper.softDelete(reviewId);
    }

    @Override
    public ReviewStatsVO getStats() {
        return reviewMapper.getStats();
    }

    @Override
    public ReviewStatsVO getSpotStats(Long spotId) {
        return reviewMapper.getSpotStats(spotId);
    }

    @Override
    public String exportReviews(String keyword, Integer status, Long spotId) {
        List<Review> reviews = reviewMapper.findAdminList(keyword, status, spotId, 0, 10000);

        StringBuilder csv = new StringBuilder();
        csv.append("ID,用户ID,用户名,景点ID,评分,标题,内容,图片数,审核状态,点赞数,回复数,创建时间\n");

        for (Review r : reviews) {
            csv.append(r.getId()).append(",")
               .append(r.getUserId()).append(",")
               .append(r.getUsername() != null ? r.getUsername() : "").append(",")
               .append(r.getSpotId()).append(",")
               .append(r.getRating()).append(",")
               .append(r.getTitle() != null ? r.getTitle() : "").append(",")
               .append("\"").append(r.getContent() != null ? r.getContent().replace("\"", "\"\"") : "").append("\"").append(",")
               .append(countImages(r.getImages())).append(",")
               .append(r.getIsApproved() == 1 ? "通过" : r.getIsApproved() == 2 ? "驳回" : "待审核").append(",")
               .append(r.getLikes()).append(",")
               .append(r.getReplyCount()).append(",")
               .append(r.getCreatedAt()).append("\n");
        }

        return csv.toString();
    }

    /* ===== 通用内容评价（spot / food / culture） ===== */

    @Override
    public PageResult<Review> getReviewsByContent(String contentType, Long contentId, Integer pageNum, Integer pageSize,
                                                  String sort, Integer rating, Boolean hasImage) {
        String type = normalizeContentType(contentType);
        long total;
        List<Review> reviews;
        int offset = (pageNum - 1) * pageSize;
        String sortOrder = "highest".equals(sort) ? "highest" : "newest";

        if (Boolean.TRUE.equals(hasImage)) {
            total = reviewMapper.countWithImagesByContent(type, contentId);
            reviews = reviewMapper.findWithImagesByContent(type, contentId, offset, pageSize, sortOrder);
        } else if (rating != null) {
            reviews = reviewMapper.findByContentIdAndRating(type, contentId, rating, offset, pageSize, sortOrder);
            total = reviews.size();
        } else {
            total = reviewMapper.countByContentId(type, contentId);
            reviews = reviewMapper.findByContentId(type, contentId, offset, pageSize, sortOrder);
        }

        Long currentUserId = SecurityUtil.getCurrentUserId();
        if (currentUserId != null && !reviews.isEmpty()) {
            List<Long> reviewIds = reviews.stream().map(Review::getId).collect(java.util.stream.Collectors.toList());
            java.util.Set<Long> likedIds = new java.util.HashSet<>(reviewLikeMapper.findLikedReviewIds(currentUserId, reviewIds));
            reviews.forEach(r -> r.setIsLiked(likedIds.contains(r.getId())));
        }
        maskAnonymous(reviews);
        return new PageResult<>(total, reviews, pageNum, pageSize);
    }

    @Override
    @Transactional
    public Review addContentReview(Long userId, String contentType, Long contentId, ReviewDTO dto) {
        String type = normalizeContentType(contentType);
        if (contentId == null) {
            throw new BusinessException(400, "内容ID不能为空");
        }
        boolean exists;
        switch (type) {
            case "food" -> exists = foodMapper.findById(contentId) != null;
            case "culture" -> exists = cultureMapper.findById(contentId) != null;
            default -> exists = spotMapper.findById(contentId) != null;
        }
        if (!exists) {
            throw new BusinessException(404, "内容不存在");
        }
        checkReviewEligibility(userId, type, contentId, dto.getContent());
        Review review = new Review();
        review.setUserId(userId);
        review.setIsAnonymous(Boolean.TRUE.equals(dto.getIsAnonymous()));
        review.setContentType(type);
        review.setContentId(contentId);
        review.setSpotId(type.equals("spot") ? contentId : null);
        review.setRating(dto.getRating());
        review.setTitle(dto.getTitle());
        review.setContent(HtmlSanitizer.plain(dto.getContent()));
        review.setImages(ImageListValidator.validate(dto.getImages()));
        reviewMapper.insert(review);
        if (userId != null) {
            memberService.awardTaskOnce(userId, 15, "review:" + review.getId(), "发表点评 +15 积分");
        }
        return reviewMapper.findById(review.getId());
    }

    @Override
    public ReviewStatsVO getContentStats(String contentType, Long contentId) {
        return reviewMapper.getContentStats(normalizeContentType(contentType), contentId);
    }

    /**
     * 评价门槛：需先收藏 / 加入行程 / 标记「想去」；并做敏感词与匿名处理。
     */
    private void checkReviewEligibility(Long userId, String type, Long contentId, String text) {
        if (userId == null) throw new BusinessException(401, "请先登录后再评价");
        String hit = SensitiveWordUtil.firstMatch(text);
        if (hit != null) throw new BusinessException(400, "评价内容包含敏感词「" + hit + "」，请修改后再提交");

        boolean eligible = false;
        Favorite favorite = favoriteMapper.findByUserAndItem(userId, type, contentId);
        if (favorite != null) eligible = true;
        if ("spot".equals(type) && favoriteMapper.findByUserIdAndSpotId(userId, contentId) != null) eligible = true;
        if (!eligible) {
            for (Favorite f : favoriteMapper.findByUserIdAndListName(userId, "想去")) {
                if (Objects.equals(type, f.getItemType()) && Objects.equals(contentId, f.getItemId())) {
                    eligible = true;
                    break;
                }
                if ("spot".equals(type) && Objects.equals(contentId, f.getSpotId())) {
                    eligible = true;
                    break;
                }
            }
        }
        if (!eligible && "spot".equals(type)) {
            for (Trip trip : tripMapper.findByUserId(userId)) {
                if (planContainsSpot(trip.getPlanData(), contentId)) {
                    eligible = true;
                    break;
                }
            }
        }
        if (!eligible) {
            throw new BusinessException(403, "请先收藏、加入行程或标记「想去」后再评价");
        }
    }

    private boolean planContainsSpot(String planData, Long spotId) {
        if (planData == null || planData.isBlank()) return false;
        try {
            JsonNode days = objectMapper.readTree(planData);
            if (!days.isArray()) return false;
            for (JsonNode day : days) {
                JsonNode spots = day.path("spots");
                if (!spots.isArray()) continue;
                for (JsonNode spot : spots) {
                    if (spot.path("spot_id").asLong() == spotId) return true;
                }
            }
        } catch (Exception ignored) {
            // 解析失败视为未加入行程
        }
        return false;
    }

    /** 匿名点评不向前端暴露用户名与用户ID */
    private void maskAnonymous(List<Review> reviews) {
        if (reviews == null) return;
        for (Review review : reviews) {
            if (Boolean.TRUE.equals(review.getIsAnonymous())) {
                review.setUsername("匿名用户");
                review.setUserId(null);
            }
        }
    }

    private String normalizeContentType(String contentType) {
        if ("food".equals(contentType) || "culture".equals(contentType)) return contentType;
        return "spot";
    }

    /** 图片数量按 JSON 数组长度统计，避免逗号分割把URL内部逗号误计 */
    private int countImages(String images) {
        if (images == null || images.isBlank()) return 0;
        try {
            JsonNode node = objectMapper.readTree(images);
            return node.isArray() ? node.size() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private void updateSpotRating(Long spotId) {
        Double avgRating = reviewMapper.calcAvgRating(spotId);
        long count = reviewMapper.countApprovedBySpotId(spotId);

        if (avgRating != null) {
            spotMapper.updateRating(spotId, avgRating, (int) count);
        }
    }
}