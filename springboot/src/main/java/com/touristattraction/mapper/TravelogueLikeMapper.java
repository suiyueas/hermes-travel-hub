package com.touristattraction.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 游记点赞 Mapper — 对应 travelogue_likes 表
 */
@Mapper
public interface TravelogueLikeMapper {

    boolean existsByTravelogueIdAndUserId(@Param("travelogueId") Long travelogueId, @Param("userId") Long userId);

    int insert(@Param("travelogueId") Long travelogueId, @Param("userId") Long userId);

    int deleteByTravelogueIdAndUserId(@Param("travelogueId") Long travelogueId, @Param("userId") Long userId);

    long countByTravelogueId(@Param("travelogueId") Long travelogueId);
}
