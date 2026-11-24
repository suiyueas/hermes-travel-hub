package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.UserPointsLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户积分日志 Mapper
 */
@Mapper
public interface UserPointsLogMapper {

    UserPointsLog findById(@Param("id") Long id);

    List<UserPointsLog> findByUserId(@Param("userId") Long userId);

    List<UserPointsLog> findByUserIdWithPaging(@Param("userId") Long userId, 
                                                @Param("offset") int offset, 
                                                @Param("limit") int limit);

    int countByUserId(@Param("userId") Long userId);

    int insert(UserPointsLog userPointsLog);

    int sumPointsByUserId(@Param("userId") Long userId);
}
