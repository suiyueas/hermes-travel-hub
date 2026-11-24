package com.touristattraction.service.vector;

import java.util.List;

/**
 * 向量检索统一接口
 * 本地开发时注入NoOp实现（跳过ES），生产环境注入ES实现
 * 通过 app.vector.enabled 配置开关控制
 */
public interface VectorSearchService {

    /**
     * 向量相似度检索
     * @param query 查询文本
     * @param topK 返回数量
     * @return 相关文档列表（按相似度排序）
     */
    List<ScoredDocument> similaritySearch(String query, int topK);

    /**
     * 向量相似度检索（带过滤条件）
     * @param query 查询文本
     * @param topK 返回数量
     * @param filterField 过滤字段名
     * @param filterValue 过滤字段值
     * @return 相关文档列表
     */
    List<ScoredDocument> similaritySearch(String query, int topK, String filterField, String filterValue);

    /**
     * 批量向量入库（索引文档）
     * @param documents 文档列表
     */
    void indexDocuments(List<VectorDocument> documents);

    /**
     * 检查索引是否存在
     * @return 是否存在
     */
    boolean indexExists();

    /**
     * 创建索引（含向量字段映射）
     */
    void createIndex();

    /**
     * 获取索引文档数量
     * @return 文档数量
     */
    long getDocumentCount();
}
