package com.touristattraction.mapper;

import com.touristattraction.entity.Travelogue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 游记 Mapper — 对应 travelogues 表
 */
@Mapper
public interface TravelogueMapper {

    Travelogue findById(@Param("id") Long id);

    List<Travelogue> findByUserId(@Param("userId") Long userId);

    List<Travelogue> findPublished(@Param("offset") Integer offset, @Param("limit") Integer limit);

    List<Travelogue> findPublishedByStyle(@Param("style") String style, @Param("offset") Integer offset, @Param("limit") Integer limit);

    long countPublished();

    long countPublishedByStyle(@Param("style") String style);

    List<Travelogue> findAll(@Param("offset") Integer offset, @Param("limit") Integer limit);

    long countAll();

    /**
     * 按关键词模糊搜索游记
     */
    List<Travelogue> findByKeyword(@Param("keyword") String keyword, @Param("limit") Integer limit);

    // ========== 审核专用查询 ==========

    /**
     * 按状态统计数量
     */
    long countByStatus(@Param("status") String status);

    /**
     * 多条件筛选游记列表
     */
    List<Travelogue> findByConditions(
            @Param("status") String status,
            @Param("keyword") String keyword,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("tag") String tag,
            @Param("spotId") Long spotId,
            @Param("offset") Integer offset,
            @Param("limit") Integer limit
    );

    /**
     * 多条件筛选总数
     */
    long countByConditions(
            @Param("status") String status,
            @Param("keyword") String keyword,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("tag") String tag,
            @Param("spotId") Long spotId
    );

    /**
     * 查找标题相似的已发布游记（用于相似度检测）
     */
    List<Travelogue> findSimilarByTitle(@Param("title") String title, @Param("excludeId") Long excludeId, @Param("limit") Integer limit);

    /**
     * 批量更新状态
     */
    int batchUpdateStatus(@Param("ids") List<Long> ids, @Param("status") String status);

    int insert(Travelogue travelogue);

    int update(Travelogue travelogue);

    int incrementViews(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    int deleteById(@Param("id") Long id);

    int batchDeleteByIds(@Param("ids") List<Long> ids);
}
