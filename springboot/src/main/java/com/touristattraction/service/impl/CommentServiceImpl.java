package com.touristattraction.service.impl;

import com.touristattraction.entity.Comment;
import com.touristattraction.entity.Travelogue;
import com.touristattraction.entity.vo.CommentVO;
import com.touristattraction.mapper.*;
import com.touristattraction.service.CommentService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.vo.UserVO;
import com.touristattraction.system.event.NotificationEvent;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.service.UserService;
import com.touristattraction.system.utils.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评论服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final TravelogueLikeMapper travelogueLikeMapper;
    private final TravelogueMapper travelogueMapper;
    private final UserFollowMapper userFollowMapper;
    private final UserService userService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public CommentVO createComment(Long userId, Long travelogueId, Long parentId, Long replyToUserId, String content) {
        // 校验游记存在
        if (travelogueMapper.findById(travelogueId) == null) {
            throw new BusinessException(404, "游记不存在");
        }

        // 如果是回复，校验父评论存在
        if (parentId != null) {
            Comment parent = commentMapper.findById(parentId);
            if (parent == null || parent.getIsDeleted()) {
                throw new BusinessException(404, "父评论不存在");
            }
        }

        String safeContent = HtmlSanitizer.plain(content);
        Comment comment = new Comment();
        comment.setTravelogueId(travelogueId);
        comment.setContentType("travelogue");
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setReplyToUserId(replyToUserId);
        comment.setContent(safeContent);
        commentMapper.insert(comment);
        publishCommentNotifications(userId, travelogueId, null, "travelogue", parentId, replyToUserId, comment.getId(), safeContent);

        return toVO(commentMapper.findById(comment.getId()), userId);
    }

    @Override
    @Transactional
    public CommentVO createComment(Long userId, Long travelogueId, Long cultureId, String contentType, Long parentId, Long replyToUserId, String content) {
        // 如果是回复，校验父评论存在
        if (parentId != null) {
            Comment parent = commentMapper.findById(parentId);
            if (parent == null || parent.getIsDeleted()) {
                throw new BusinessException(404, "父评论不存在");
            }
        }

        String safeContent = HtmlSanitizer.plain(content);
        Comment comment = new Comment();
        comment.setContentType(contentType != null ? contentType : "travelogue");
        if ("culture".equals(contentType)) {
            comment.setCultureId(cultureId);
        } else {
            comment.setTravelogueId(travelogueId);
        }
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setReplyToUserId(replyToUserId);
        comment.setContent(safeContent);
        commentMapper.insert(comment);
        publishCommentNotifications(userId, travelogueId, cultureId, comment.getContentType(),
                parentId, replyToUserId, comment.getId(), safeContent);

        return toVO(commentMapper.findById(comment.getId()), userId);
    }

    /**
     * 评论/回复成功后发布通知事件：
     * - 一级评论通知内容作者
     * - 回复通知被回复人（或父评论作者）
     * - 自己评论自己不通知
     */
    private void publishCommentNotifications(Long commenterId, Long travelogueId, Long cultureId,
                                            String contentType, Long parentId, Long replyToUserId,
                                            Long commentId, String rawContent) {
        try {
            String commenterName = "有人";
            try {
                UserVO commenter = userService.getUserById(commenterId);
                if (commenter != null && commenter.getUsername() != null) {
                    commenterName = commenter.getUsername();
                }
            } catch (Exception ignored) {
                // 用户名获取失败不影响通知
            }

            String excerpt = rawContent == null ? "" : rawContent;
            if (excerpt.length() > 40) {
                excerpt = excerpt.substring(0, 40) + "…";
            }

            boolean isCulture = "culture".equals(contentType);
            Set<Long> recipients = new LinkedHashSet<>();
            if (!isCulture && travelogueId != null) {
                Travelogue travelogue = travelogueMapper.findById(travelogueId);
                if (travelogue != null && travelogue.getUserId() != null) {
                    recipients.add(travelogue.getUserId());
                }
            }
            if (replyToUserId != null) {
                recipients.add(replyToUserId);
            } else if (parentId != null) {
                Comment parent = commentMapper.findById(parentId);
                if (parent != null && parent.getUserId() != null) {
                    recipients.add(parent.getUserId());
                }
            }
            recipients.remove(commenterId);
            if (recipients.isEmpty()) return;

            boolean isReply = replyToUserId != null || parentId != null;
            String title = isReply ? "你的评论收到了回复"
                    : (isCulture ? "有人评论了文化内容" : "有人评论了你的游记");
            String content = commenterName + "：" + excerpt;
            String jumpUrl = isCulture ? "/cultures/" + cultureId : "/travelogues/" + travelogueId;

            for (Long userId : recipients) {
                eventPublisher.publishEvent(new NotificationEvent(
                        userId, "interact", title, content, jumpUrl, "page",
                        String.valueOf(commentId), "comment"));
            }
        } catch (Exception e) {
            log.warn("发布评论通知失败, commentId={}", commentId, e);
        }
    }

    @Override
    public PageResult<CommentVO> getTopLevelComments(Long travelogueId, Long currentUserId, Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        long total = commentMapper.countTopLevelByTravelogueId(travelogueId);
        List<Comment> comments = commentMapper.findTopLevelByTravelogueId(travelogueId, offset, pageSize);

        List<CommentVO> voList = new ArrayList<>();
        for (Comment comment : comments) {
            CommentVO vo = toVO(comment, currentUserId);
            // 加载前2条子评论
            List<Comment> children = commentMapper.findChildrenByParentId(comment.getId(), 0, 2);
            vo.setChildren(children.stream().map(c -> toVO(c, currentUserId)).collect(Collectors.toList()));
            vo.setChildrenCount((int) commentMapper.countChildrenByParentId(comment.getId()));
            voList.add(vo);
        }

        return new PageResult<>(total, voList, pageNum, pageSize);
    }

    @Override
    public PageResult<CommentVO> getCultureComments(Long cultureId, Long currentUserId, Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        long total = commentMapper.countTopLevelByCultureId(cultureId);
        List<Comment> comments = commentMapper.findTopLevelByCultureId(cultureId, offset, pageSize);

        List<CommentVO> voList = new ArrayList<>();
        for (Comment comment : comments) {
            CommentVO vo = toVO(comment, currentUserId);
            // 加载前2条子评论
            List<Comment> children = commentMapper.findChildrenByParentId(comment.getId(), 0, 2);
            vo.setChildren(children.stream().map(c -> toVO(c, currentUserId)).collect(Collectors.toList()));
            vo.setChildrenCount((int) commentMapper.countChildrenByParentId(comment.getId()));
            voList.add(vo);
        }

        return new PageResult<>(total, voList, pageNum, pageSize);
    }

    @Override
    public PageResult<CommentVO> getChildComments(Long parentId, Long currentUserId, Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        long total = commentMapper.countChildrenByParentId(parentId);
        List<Comment> comments = commentMapper.findChildrenByParentId(parentId, offset, pageSize);
        List<CommentVO> voList = comments.stream().map(c -> toVO(c, currentUserId)).collect(Collectors.toList());
        return new PageResult<>(total, voList, pageNum, pageSize);
    }

    @Override
    @Transactional
    public boolean toggleCommentLike(Long commentId, Long userId) {
        Comment comment = commentMapper.findById(commentId);
        if (comment == null || comment.getIsDeleted()) {
            throw new BusinessException(404, "评论不存在");
        }

        boolean alreadyLiked = commentLikeMapper.existsByCommentIdAndUserId(commentId, userId);
        if (alreadyLiked) {
            commentLikeMapper.deleteByCommentIdAndUserId(commentId, userId);
            commentMapper.decrementLikes(commentId);
            return false;
        } else {
            commentLikeMapper.insert(commentId, userId);
            commentMapper.incrementLikes(commentId);
            return true;
        }
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId, Long userId) {
        Comment comment = commentMapper.findById(commentId);
        if (comment == null) {
            throw new BusinessException(404, "评论不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权删除他人评论");
        }
        commentMapper.softDelete(commentId);
    }

    @Override
    public long getCommentCount(Long travelogueId) {
        return commentMapper.countByTravelogueId(travelogueId);
    }

    @Override
    @Transactional
    public boolean toggleTravelogueLike(Long travelogueId, Long userId) {
        if (travelogueMapper.findById(travelogueId) == null) {
            throw new BusinessException(404, "游记不存在");
        }

        boolean alreadyLiked = travelogueLikeMapper.existsByTravelogueIdAndUserId(travelogueId, userId);
        if (alreadyLiked) {
            travelogueLikeMapper.deleteByTravelogueIdAndUserId(travelogueId, userId);
            return false;
        } else {
            travelogueLikeMapper.insert(travelogueId, userId);
            return true;
        }
    }

    @Override
    public boolean isTravelogueLiked(Long travelogueId, Long userId) {
        return travelogueLikeMapper.existsByTravelogueIdAndUserId(travelogueId, userId);
    }

    @Override
    public long getTravelogueLikeCount(Long travelogueId) {
        return travelogueLikeMapper.countByTravelogueId(travelogueId);
    }

    @Override
    @Transactional
    public boolean toggleFollow(Long followerId, Long followingId) {
        if (followerId.equals(followingId)) {
            throw new BusinessException(400, "不能关注自己");
        }

        boolean alreadyFollowing = userFollowMapper.existsByFollowerIdAndFollowingId(followerId, followingId);
        if (alreadyFollowing) {
            userFollowMapper.deleteByFollowerIdAndFollowingId(followerId, followingId);
            return false;
        } else {
            userFollowMapper.insert(followerId, followingId);
            return true;
        }
    }

    @Override
    public boolean isFollowing(Long followerId, Long followingId) {
        return userFollowMapper.existsByFollowerIdAndFollowingId(followerId, followingId);
    }

    private CommentVO toVO(Comment comment, Long currentUserId) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setTravelogueId(comment.getTravelogueId());
        vo.setUserId(comment.getUserId());
        vo.setParentId(comment.getParentId());
        vo.setReplyToUserId(comment.getReplyToUserId());
        vo.setContent(comment.getContent());
        vo.setLikesCount(comment.getLikesCount());
        vo.setCreatedAt(comment.getCreatedAt());

        // 获取用户名
        try {
            UserVO user = userService.getUserById(comment.getUserId());
            vo.setUsername(user != null ? user.getUsername() : "用户#" + comment.getUserId());
        } catch (Exception e) {
            vo.setUsername("用户#" + comment.getUserId());
        }

        // 获取被回复者用户名
        if (comment.getReplyToUserId() != null) {
            try {
                UserVO replyToUser = userService.getUserById(comment.getReplyToUserId());
                vo.setReplyToUsername(replyToUser != null ? replyToUser.getUsername() : "用户#" + comment.getReplyToUserId());
            } catch (Exception e) {
                vo.setReplyToUsername("用户#" + comment.getReplyToUserId());
            }
        }

        // 当前用户是否已点赞
        if (currentUserId != null) {
            vo.setIsLikedByMe(commentLikeMapper.existsByCommentIdAndUserId(comment.getId(), currentUserId));
            vo.setIsOwner(comment.getUserId().equals(currentUserId));
        } else {
            vo.setIsLikedByMe(false);
            vo.setIsOwner(false);
        }

        vo.setChildren(Collections.emptyList());
        vo.setChildrenCount(0);

        return vo;
    }
}
