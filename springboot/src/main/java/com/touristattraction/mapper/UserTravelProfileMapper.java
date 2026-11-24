package com.touristattraction.mapper;

import com.touristattraction.entity.UserTravelProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户旅行画像Mapper
 */
@Mapper
public interface UserTravelProfileMapper {

    int insert(UserTravelProfile profile);

    int update(UserTravelProfile profile);

    UserTravelProfile selectByUserId(@Param("userId") Long userId);

    int incrementTripStats(@Param("userId") Long userId, @Param("days") Integer days, @Param("dailySpend") Double dailySpend);

    int updateInterestChanges(@Param("userId") Long userId, @Param("interestChanges") String interestChanges);

    int updatePersonalityTags(@Param("userId") Long userId, @Param("personalityTags") String personalityTags);
}
