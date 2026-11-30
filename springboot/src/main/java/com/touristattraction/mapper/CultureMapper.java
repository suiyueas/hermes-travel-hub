package com.touristattraction.mapper;

import com.touristattraction.entity.Culture;
import com.touristattraction.entity.dto.CultureQueryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文化内容 Mapper — 对应 cultures 表
 */
@Mapper
public interface CultureMapper {

    Culture findById(@Param("id") Long id);

    /** 查询尚无结构化详细介绍的文化内容 ID（用于批量补全） */
    @Select("SELECT id FROM cultures WHERE detail IS NULL OR detail = '' ORDER BY id LIMIT #{limit}")
    List<Long> findIdsWithoutDetail(@Param("limit") int limit);

    List<Culture> findByCondition(CultureQueryDTO query);

    List<Culture> findByCategory(@Param("category") String category, @Param("limit") Integer limit);

    List<Culture> findBySpotId(@Param("spotId") Long spotId);

    /**
     * 按关键词模糊搜索文化
     */
    List<Culture> findByKeyword(@Param("keyword") String keyword, @Param("limit") Integer limit);

    int insert(Culture culture);

    int update(Culture culture);

    int deleteById(@Param("id") Long id);

    long count(CultureQueryDTO query);

    int incrementViews(@Param("id") Long id);

    /**
     * 更新文化评分和评价数
     */
    int updateRating(@Param("id") Long id, @Param("rating") Double rating, @Param("reviewCount") Integer reviewCount);
}
