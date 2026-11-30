package com.touristattraction.mapper;

import com.touristattraction.entity.Food;
import com.touristattraction.entity.dto.FoodQueryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 美食 Mapper — 对应 foods 表
 */
@Mapper
public interface FoodMapper {

    Food findById(@Param("id") Long id);

    /** 查询尚无结构化详细介绍的美食 ID（用于批量补全） */
    @Select("SELECT id FROM foods WHERE detail IS NULL OR detail = '' ORDER BY id LIMIT #{limit}")
    List<Long> findIdsWithoutDetail(@Param("limit") int limit);

    List<Food> findByCondition(FoodQueryDTO query);

    List<Food> findByCity(@Param("city") String city, @Param("limit") Integer limit);

    List<Food> findBySpotId(@Param("spotId") Long spotId);

    /**
     * 按关键词模糊搜索美食
     */
    List<Food> findByKeyword(@Param("keyword") String keyword, @Param("limit") Integer limit);

    int insert(Food food);

    int update(Food food);

    int deleteById(@Param("id") Long id);

    long count(FoodQueryDTO query);

    /**
     * 更新美食评分和评价数
     */
    int updateRating(@Param("id") Long id, @Param("rating") Double rating, @Param("reviewCount") Integer reviewCount);
}
