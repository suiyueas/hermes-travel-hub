package com.touristattraction.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 评论点赞 Mapper — 对应 comment_likes 表
 */
@Mapper
public interface CommentLikeMapper {

    /**
     * 检查用户是否已点赞某评论
     */
    boolean existsByCommentIdAndUserId(@Param("commentId") Long commentId, @Param("userId") Long userId);

    /**
     * 添加点赞
     */
    int insert(@Param("commentId") Long commentId, @Param("userId") Long userId);

    /**
     * 取消点赞
     */
    int deleteByCommentIdAndUserId(@Param("commentId") Long commentId, @Param("userId") Long userId);
}
