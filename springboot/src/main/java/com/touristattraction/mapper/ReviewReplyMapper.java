package com.touristattraction.mapper;

import com.touristattraction.entity.ReviewReply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评价回复 Mapper — 对应 review_replies 表
 */
@Mapper
public interface ReviewReplyMapper {

    ReviewReply findById(@Param("id") Long id);

    List<ReviewReply> findByReviewId(@Param("reviewId") Long reviewId, @Param("offset") Integer offset, @Param("limit") Integer limit);

    long countByReviewId(@Param("reviewId") Long reviewId);

    int insert(ReviewReply reviewReply);

    int softDelete(@Param("id") Long id);
}
