package com.touristattraction.mapper;

import com.touristattraction.entity.Review;
import com.touristattraction.entity.vo.ReviewStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评价 Mapper — 对应 reviews 表
 */
@Mapper
public interface ReviewMapper {

    Review findById(@Param("id") Long id);

    List<Review> findBySpotId(@Param("spotId") Long spotId, @Param("offset") Integer offset, @Param("limit") Integer limit, @Param("sort") String sort);

    List<Review> findByUserId(@Param("userId") Long userId);

    long countBySpotId(@Param("spotId") Long spotId);

    int insert(Review review);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status, @Param("rejectReason") String rejectReason);

    int incrementLikes(@Param("id") Long id);

    int decrementLikes(@Param("id") Long id);

    int softDelete(@Param("id") Long id);

    int updateReplyCount(@Param("id") Long id, @Param("increment") int increment);

    /**
     * 查询精选评价（高评分 + 高点赞）
     */
    List<Review> findHighlights(@Param("spotId") Long spotId, @Param("limit") Integer limit);

    /**
     * 管理端：分页查询评价列表（支持筛选）
     */
    List<Review> findAdminList(@Param("keyword") String keyword,
                               @Param("status") Integer status,
                               @Param("spotId") Long spotId,
                               @Param("offset") Integer offset,
                               @Param("limit") Integer limit);

    long countAdminList(@Param("keyword") String keyword,
                        @Param("status") Integer status,
                        @Param("spotId") Long spotId);

    /**
     * 统计评价数据
     */
    ReviewStatsVO getStats();

    /**
     * 计算景点平均评分
     */
    Double calcAvgRating(@Param("spotId") Long spotId);

    /**
     * 统计景点评价数
     */
    long countApprovedBySpotId(@Param("spotId") Long spotId);

    /**
     * 按评分筛选
     */
    List<Review> findBySpotIdAndRating(@Param("spotId") Long spotId,
                                       @Param("rating") Integer rating,
                                       @Param("offset") Integer offset,
                                       @Param("limit") Integer limit,
                                       @Param("sort") String sort);

    /**
     * 有图评价
     */
    List<Review> findWithImages(@Param("spotId") Long spotId,
                                @Param("offset") Integer offset,
                                @Param("limit") Integer limit,
                                @Param("sort") String sort);

    long countWithImages(@Param("spotId") Long spotId);

    /**
     * 查询某景点评价评分分布统计
     */
    ReviewStatsVO getSpotStats(@Param("spotId") Long spotId);

    /* ===== 通用内容评价（spot / food / culture） ===== */

    List<Review> findByContentId(@Param("contentType") String contentType,
                                 @Param("contentId") Long contentId,
                                 @Param("offset") Integer offset,
                                 @Param("limit") Integer limit,
                                 @Param("sort") String sort);

    long countByContentId(@Param("contentType") String contentType, @Param("contentId") Long contentId);

    List<Review> findByContentIdAndRating(@Param("contentType") String contentType,
                                          @Param("contentId") Long contentId,
                                          @Param("rating") Integer rating,
                                          @Param("offset") Integer offset,
                                          @Param("limit") Integer limit,
                                          @Param("sort") String sort);

    List<Review> findWithImagesByContent(@Param("contentType") String contentType,
                                         @Param("contentId") Long contentId,
                                         @Param("offset") Integer offset,
                                         @Param("limit") Integer limit,
                                         @Param("sort") String sort);

    long countWithImagesByContent(@Param("contentType") String contentType, @Param("contentId") Long contentId);

    ReviewStatsVO getContentStats(@Param("contentType") String contentType, @Param("contentId") Long contentId);

    Double calcAvgRatingByContent(@Param("contentType") String contentType, @Param("contentId") Long contentId);

    long countApprovedByContent(@Param("contentType") String contentType, @Param("contentId") Long contentId);

    /** 摘要用：取已审核点评（按点赞数优先，保证引用有代表性） */
    List<Review> findApprovedForSummary(@Param("contentType") String contentType,
                                        @Param("contentId") Long contentId,
                                        @Param("limit") Integer limit);
}
