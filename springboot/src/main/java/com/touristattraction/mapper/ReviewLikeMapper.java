package com.touristattraction.mapper;

import com.touristattraction.entity.ReviewLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评价点赞 Mapper — 对应 review_likes 表
 */
@Mapper
public interface ReviewLikeMapper {

    ReviewLike findByReviewAndUser(@Param("reviewId") Long reviewId, @Param("userId") Long userId);

    int insert(ReviewLike reviewLike);

    int deleteByReviewAndUser(@Param("reviewId") Long reviewId, @Param("userId") Long userId);

    long countByReviewId(@Param("reviewId") Long reviewId);

    /**
     * 批量查询用户点赞的评价ID列表（用于 isLiked 注入）
     */
    List<Long> findLikedReviewIds(@Param("userId") Long userId, @Param("reviewIds") List<Long> reviewIds);
}
