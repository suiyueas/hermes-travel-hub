package com.touristattraction.service;

import com.touristattraction.entity.Review;
import com.touristattraction.entity.ReviewReply;
import com.touristattraction.entity.dto.ReviewAuditDTO;
import com.touristattraction.entity.dto.ReviewDTO;
import com.touristattraction.entity.dto.ReviewReplyDTO;
import com.touristattraction.entity.vo.ReviewStatsVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 评价服务接口
 */
public interface ReviewService {

    /**
     * 用户端：获取景点评价列表
     */
    PageResult<Review> getReviewsBySpotId(Long spotId, Integer pageNum, Integer pageSize, String sort, Integer rating, Boolean hasImage);

    /**
     * 用户端：发表评价
     */
    Review addReview(Long userId, ReviewDTO dto);

    /**
     * 用户端：点赞/取消点赞
     */
    void toggleLike(Long userId, Long reviewId);

    /**
     * 用户端：删除自己的评价（软删除）
     */
    void deleteReview(Long userId, Long reviewId);

    /**
     * 用户端：获取精选评价
     */
    List<Review> getHighlights(Long spotId, Integer limit);

    /**
     * 用户端：回复评价
     */
    ReviewReply addReply(Long userId, ReviewReplyDTO dto);

    /**
     * 用户端：获取评价回复列表
     */
    PageResult<ReviewReply> getReplies(Long reviewId, Integer pageNum, Integer pageSize);

    /**
     * 管理端：获取评价列表
     */
    PageResult<Review> getAdminReviews(String keyword, Integer status, Long spotId, Integer pageNum, Integer pageSize);

    /**
     * 管理端：审核评价
     */
    void auditReview(Long reviewId, ReviewAuditDTO dto);

    /**
     * 管理端：管理员回复评价
     */
    ReviewReply adminReply(Long adminUserId, ReviewReplyDTO dto);

    /**
     * 管理端：删除评价（软删除）
     */
    void adminDeleteReview(Long reviewId);

    /**
     * 管理端：获取评价统计
     */
    ReviewStatsVO getStats();

    /**
     * 管理端：导出评价数据（返回CSV内容）
     */
    String exportReviews(String keyword, Integer status, Long spotId);

    /**
     * 用户端：获取景点评价统计（平均分+分布）
     */
    ReviewStatsVO getSpotStats(Long spotId);

    /* ===== 通用内容评价（spot / food / culture） ===== */

    PageResult<Review> getReviewsByContent(String contentType, Long contentId, Integer pageNum, Integer pageSize,
                                           String sort, Integer rating, Boolean hasImage);

    Review addContentReview(Long userId, String contentType, Long contentId, ReviewDTO dto);

    ReviewStatsVO getContentStats(String contentType, Long contentId);
}
