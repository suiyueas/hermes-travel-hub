package com.touristattraction.mapper;

import com.touristattraction.entity.RagDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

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

    /** 按实体 UPSERT：实体编辑后刷新已有知识文档（uk_doc_type_entity） */
    int upsertSpot(@Param("entityId") Long entityId);

    int upsertFood(@Param("entityId") Long entityId);

    int upsertCulture(@Param("entityId") Long entityId);

    int upsertTravelogue(@Param("entityId") Long entityId);
}
