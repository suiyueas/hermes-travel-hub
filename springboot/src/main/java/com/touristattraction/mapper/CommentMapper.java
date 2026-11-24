package com.touristattraction.mapper;

import com.touristattraction.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评论 Mapper — 对应 comments 表
 */
@Mapper
public interface CommentMapper {

    Comment findById(@Param("id") Long id);

    /**
     * 查询游记的一级评论（分页）
     */
    List<Comment> findTopLevelByTravelogueId(@Param("travelogueId") Long travelogueId,
                                              @Param("offset") Integer offset,
                                              @Param("limit") Integer limit);

    /**
     * 统计游记的一级评论数
     */
    long countTopLevelByTravelogueId(@Param("travelogueId") Long travelogueId);

    /**
     * 查询某一级评论的子评论（分页）
     */
    List<Comment> findChildrenByParentId(@Param("parentId") Long parentId,
                                          @Param("offset") Integer offset,
                                          @Param("limit") Integer limit);

    /**
     * 统计子评论数
     */
    long countChildrenByParentId(@Param("parentId") Long parentId);

    int insert(Comment comment);

    int updateContent(@Param("id") Long id, @Param("content") String content);

    int softDelete(@Param("id") Long id);

    int incrementLikes(@Param("id") Long id);

    int decrementLikes(@Param("id") Long id);

    /**
     * 统计游记的总评论数（包括子评论）
     */
    long countByTravelogueId(@Param("travelogueId") Long travelogueId);

    /**
     * 查询用户的所有评论
     */
    List<Comment> findByUserId(@Param("userId") Long userId);

    /**
     * 查询文化内容的一级评论（分页）
     */
    List<Comment> findTopLevelByCultureId(@Param("cultureId") Long cultureId,
                                          @Param("offset") Integer offset,
                                          @Param("limit") Integer limit);

    /**
     * 统计文化内容的一级评论数
     */
    long countTopLevelByCultureId(@Param("cultureId") Long cultureId);

    /**
     * 统计文化内容的总评论数（包括子评论）
     */
    long countByCultureId(@Param("cultureId") Long cultureId);
}
