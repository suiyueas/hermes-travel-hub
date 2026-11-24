package com.touristattraction.controller;

import com.touristattraction.entity.vo.CommentVO;
import com.touristattraction.service.CommentService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 评论控制器
 */
@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /**
     * 发表评论
     */
    @PostMapping
    public Result<CommentVO> createComment(@RequestBody Map<String, Object> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        String contentType = body.get("contentType") != null ? body.get("contentType").toString() : "travelogue";
        Long travelogueId = null;
        Long cultureId = null;
        
        if ("culture".equals(contentType)) {
            cultureId = body.get("cultureId") != null ? Long.valueOf(body.get("cultureId").toString()) : null;
        } else {
            travelogueId = body.get("travelogueId") != null ? Long.valueOf(body.get("travelogueId").toString()) : null;
        }
        
        Long parentId = body.get("parentId") != null ? Long.valueOf(body.get("parentId").toString()) : null;
        Long replyToUserId = body.get("replyToUserId") != null ? Long.valueOf(body.get("replyToUserId").toString()) : null;
        String content = (String) body.get("content");
        return Result.success(commentService.createComment(userId, travelogueId, cultureId, contentType, parentId, replyToUserId, content));
    }

    /**
     * 获取游记的一级评论
     */
    @GetMapping("/travelogue/{travelogueId}")
    public Result<PageResult<CommentVO>> getTopLevelComments(
            @PathVariable Long travelogueId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        Long currentUserId = null;
        try {
            currentUserId = SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            // 未登录用户
        }
        return Result.success(commentService.getTopLevelComments(travelogueId, currentUserId, pageNum, pageSize));
    }

    /**
     * 获取文化内容的一级评论
     */
    @GetMapping("/culture/{cultureId}")
    public Result<PageResult<CommentVO>> getCultureComments(
            @PathVariable Long cultureId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        Long currentUserId = null;
        try {
            currentUserId = SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            // 未登录用户
        }
        return Result.success(commentService.getCultureComments(cultureId, currentUserId, pageNum, pageSize));
    }

    /**
     * 获取子评论
     */
    @GetMapping("/{parentId}/children")
    public Result<PageResult<CommentVO>> getChildComments(
            @PathVariable Long parentId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Long currentUserId = null;
        try {
            currentUserId = SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            // 未登录用户
        }
        return Result.success(commentService.getChildComments(parentId, currentUserId, pageNum, pageSize));
    }

    /**
     * 点赞/取消点赞评论
     */
    @PostMapping("/{id}/like")
    public Result<Boolean> toggleCommentLike(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(commentService.toggleCommentLike(id, userId));
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        commentService.deleteComment(id, userId);
        return Result.success();
    }

    /**
     * 点赞/取消点赞游记
     */
    @PostMapping("/travelogue/{travelogueId}/like")
    public Result<Boolean> toggleTravelogueLike(@PathVariable Long travelogueId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(commentService.toggleTravelogueLike(travelogueId, userId));
    }

    /**
     * 获取游记点赞状态和数量
     */
    @GetMapping("/travelogue/{travelogueId}/like-status")
    public Result<Map<String, Object>> getTravelogueLikeStatus(@PathVariable Long travelogueId) {
        Long currentUserId = null;
        try {
            currentUserId = SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            // 未登录
        }
        boolean isLiked = currentUserId != null && commentService.isTravelogueLiked(travelogueId, currentUserId);
        long likeCount = commentService.getTravelogueLikeCount(travelogueId);
        return Result.success(Map.of("isLiked", isLiked, "likeCount", likeCount));
    }

    /**
     * 关注/取消关注用户
     */
    @PostMapping("/follow/{userId}")
    public Result<Boolean> toggleFollow(@PathVariable Long userId) {
        Long followerId = SecurityUtil.getCurrentUserId();
        return Result.success(commentService.toggleFollow(followerId, userId));
    }

    /**
     * 获取关注状态
     */
    @GetMapping("/follow-status/{userId}")
    public Result<Boolean> getFollowStatus(@PathVariable Long userId) {
        Long followerId = null;
        try {
            followerId = SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            return Result.success(false);
        }
        return Result.success(commentService.isFollowing(followerId, userId));
    }
}
