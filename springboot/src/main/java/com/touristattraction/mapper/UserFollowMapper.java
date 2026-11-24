package com.touristattraction.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户关注 Mapper — 对应 user_follows 表
 */
@Mapper
public interface UserFollowMapper {

    boolean existsByFollowerIdAndFollowingId(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    int insert(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    int deleteByFollowerIdAndFollowingId(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    long countFollowers(@Param("userId") Long userId);

    long countFollowing(@Param("userId") Long userId);
}
