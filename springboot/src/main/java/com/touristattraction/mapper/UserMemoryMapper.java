package com.touristattraction.mapper;

import com.touristattraction.entity.UserMemory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 用户记忆Mapper
 */
@Mapper
public interface UserMemoryMapper {

    int insert(UserMemory memory);

    int update(UserMemory memory);

    int deleteById(@Param("id") Long id);

    UserMemory selectById(@Param("id") Long id);

    List<UserMemory> selectByUserId(@Param("userId") Long userId);

    List<UserMemory> selectByUserAndCategory(@Param("userId") Long userId, @Param("category") String category);

    List<UserMemory> selectByUserAndType(@Param("userId") Long userId, @Param("memoryType") String memoryType);

    UserMemory selectByUserAndKey(@Param("userId") Long userId, @Param("memoryKey") String memoryKey);

    int incrementStrength(@Param("id") Long id);

    int batchInsert(@Param("list") List<UserMemory> list);

    int batchDelete(@Param("ids") List<Long> ids);

    List<UserMemory> selectTopByUserId(@Param("userId") Long userId, @Param("limit") int limit);
}
