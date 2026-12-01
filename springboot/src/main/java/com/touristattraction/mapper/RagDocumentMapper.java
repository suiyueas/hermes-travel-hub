package com.touristattraction.mapper;

import com.touristattraction.entity.RagDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

/**
 * RAG知识库Mapper
 */
@Mapper
public interface RagDocumentMapper {

    int insert(RagDocument document);

    int update(RagDocument document);

    int deleteById(@Param("id") Long id);

    RagDocument selectById(@Param("id") Long id);

    /**
     * 全文检索文档
     */
    List<RagDocument> searchByContent(@Param("keyword") String keyword, @Param("limit") int limit);

    /**
     * 模糊检索文档（中文兜底：MySQL 默认全文索引不支持中文分词）
     */
    List<RagDocument> searchByLike(@Param("keyword") String keyword, @Param("limit") int limit);

    /**
     * 按类型检索文档
     */
    List<RagDocument> searchByType(@Param("docType") String docType, @Param("keyword") String keyword, @Param("limit") int limit);

    /**
     * 获取热门文档
     */
    List<RagDocument> selectHot(@Param("docType") String docType, @Param("limit") int limit);

    /**
     * 根据实体ID获取文档
     */
    RagDocument selectByEntity(@Param("docType") String docType, @Param("entityId") Long entityId);

    /**
     * 批量插入文档
     */
    int batchInsert(@Param("list") List<RagDocument> list);

    /**
     * 同步实体数据到知识库
     */
    int syncFromSpots();

    int syncFromFoods();

    int syncFromCultures();

    int syncFromReviews();

    int syncFromTravelogues();

    /** 管理端：分页列出知识文档（可按类型/关键词筛选） */
    List<RagDocument> selectList(@Param("docType") String docType,
                                 @Param("keyword") String keyword,
                                 @Param("offset") int offset,
                                 @Param("limit") int limit);

    /** 管理端：统计文档总数（可按类型/关键词筛选） */
    long countList(@Param("docType") String docType, @Param("keyword") String keyword);

    /** 管理端：按类型统计文档数量 */
    List<Map<String, Object>> countByType();

    /** 按实体 UPSERT：实体编辑后刷新已有知识文档（uk_doc_type_entity） */
    int upsertSpot(@Param("entityId") Long entityId);

    int upsertFood(@Param("entityId") Long entityId);

    int upsertCulture(@Param("entityId") Long entityId);

    int upsertTravelogue(@Param("entityId") Long entityId);
}
