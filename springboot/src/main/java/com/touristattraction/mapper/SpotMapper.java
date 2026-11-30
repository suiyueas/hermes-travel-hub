package com.touristattraction.mapper;

import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.SpotQueryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 景点 Mapper — 对应 spots 表
 */
@Mapper
public interface SpotMapper {

    Spot findById(@Param("id") Long id);

    /** 查询尚无结构化详细介绍的景点 ID（用于批量补全） */
    @Select("SELECT id FROM spots WHERE detail IS NULL OR detail = '' ORDER BY id LIMIT #{limit}")
    List<Long> findIdsWithoutDetail(@Param("limit") int limit);

    List<Spot> findByCondition(SpotQueryDTO query);

    List<Spot> findHotSpots(@Param("limit") Integer limit);

    List<Spot> findByTag(@Param("tag") String tag, @Param("limit") Integer limit);

    List<Spot> findByIds(@Param("ids") List<Long> ids);

    /**
     * 按关键词模糊搜索景点
     */
    List<Spot> findByKeyword(@Param("keyword") String keyword, @Param("limit") Integer limit);

    /**
     * 查询景点摘要信息（用于 AI Prompt 上下文）
     */
    List<Spot> findSpotSummaries(@Param("limit") Integer limit);

    int insert(Spot spot);

    int update(Spot spot);

    int deleteById(@Param("id") Long id);

    long count(SpotQueryDTO query);

    /**
     * 更新景点评分和评价数
     */
    int updateRating(@Param("id") Long id, @Param("rating") Double rating, @Param("reviewCount") Integer reviewCount);
}
