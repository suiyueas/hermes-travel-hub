package com.touristattraction.service;

import com.touristattraction.entity.vo.CommentVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 评论服务接口
 */
public interface CommentService {

    /**
     * 发表评论
     */
    CommentVO createComment(Long userId, Long travelogueId, Long parentId, Long replyToUserId, String content);

    /**
     * 发表评论（支持文化内容）
     */
    CommentVO createComment(Long userId, Long travelogueId, Long cultureId, String contentType, Long parentId, Long replyToUserId, String content);

    /**
     * 获取游记的一级评论（分页）
     */
    PageResult<CommentVO> getTopLevelComments(Long travelogueId, Long currentUserId, Integer pageNum, Integer pageSize);

    /**
     * 获取文化内容的一级评论（分页）
     */
    PageResult<CommentVO> getCultureComments(Long cultureId, Long currentUserId, Integer pageNum, Integer pageSize);

    /**
     * 获取某评论的子评论（分页）
     */
    PageResult<CommentVO> getChildComments(Long commentId, Long currentUserId, Integer pageNum, Integer pageSize);

    /**
     * 点赞/取消点赞评论
     */
    boolean toggleCommentLike(Long commentId, Long userId);

    /**
     * 删除评论（软删除，仅作者或管理员）
     */
    void deleteComment(Long commentId, Long userId);

    /**
     * 获取游记的总评论数
     */
    long getCommentCount(Long travelogueId);

    /**
     * 点赞/取消点赞游记
     */
    boolean toggleTravelogueLike(Long travelogueId, Long userId);

    /**
     * 检查用户是否已点赞游记
     */
    boolean isTravelogueLiked(Long travelogueId, Long userId);

    /**
     * 获取游记点赞数
     */
    long getTravelogueLikeCount(Long travelogueId);

    /**
     * 关注/取消关注用户
     */
    boolean toggleFollow(Long followerId, Long followingId);

    /**
     * 检查是否已关注
     */
    boolean isFollowing(Long followerId, Long followingId);
}
