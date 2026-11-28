package com.touristattraction.service;

import com.touristattraction.entity.RagDocument;
import java.util.List;
import java.util.Map;

/**
 * RAG知识库服务
 * 检索增强生成（Retrieval-Augmented Generation）
 */
public interface RagService {

    /**
     * 搜索知识库
     * @param query 查询文本
     * @param limit 返回数量
     * @return 相关文档列表
     */
    List<RagDocument> search(String query, int limit);

    /** 搜索并附带本次检索的相关度分数（向量相似度或关键词命中估算） */
    List<RagDocument> searchWithScores(String query, int limit);

    /**
     * 按类型搜索知识库
     */
    List<RagDocument> searchByType(String docType, String query, int limit);

    /**
     * 获取热门知识
     */
    List<RagDocument> getHotDocuments(String docType, int limit);

    /**
     * 根据实体获取知识文档
     */
    RagDocument getDocumentByEntity(String docType, Long entityId);

    /**
     * 同步所有数据到知识库
     * @return 同步结果统计
     */
    Map<String, Integer> syncAllData();

    /**
     * 同步单个实体到知识库
     */
    void syncEntity(String docType, Long entityId);

    /**
     * 构建RAG上下文（用于AI提示词注入）
     * @param query 用户查询
     * @param limit 返回数量
     * @return 格式化的上下文字符串
     */
    String buildRagContext(String query, int limit);

    /**
     * 增强AI回复的事实性
     * @param query 用户查询
     * @param aiResponse AI原始回复
     * @return 增强后的回复
     */
    String enhanceResponse(String query, String aiResponse);
}
