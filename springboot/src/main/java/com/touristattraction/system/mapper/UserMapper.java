package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户 Mapper — 对应 users 表
 */
@Mapper
public interface UserMapper {

    User findById(@Param("id") Long id);

    User findByUsername(@Param("username") String username);

    User findByEmail(@Param("email") String email);

    User findByPhone(@Param("phone") String phone);

    List<User> findAll();

    List<User> findByKeyword(@Param("keyword") String keyword);

    /**
     * 按条件筛选目标用户（用于定向通知），条件全为空时返回全部用户
     */
    List<User> findByCondition(@Param("role") String role,
                               @Param("memberLevelId") Integer memberLevelId,
                               @Param("minPoints") Integer minPoints,
                               @Param("registeredDays") Integer registeredDays);

    /** 按用户ID集合查询（定向通知-指定用户） */
    List<User> findByIds(@Param("ids") List<Long> ids);

    /** 按常去城市查询（定向通知-按城市，来自 user_travel_profiles.visited_cities） */
    List<User> findByCity(@Param("city") String city);

    int insert(User user);

    int update(User user);

    int deleteById(@Param("id") Long id);
}
