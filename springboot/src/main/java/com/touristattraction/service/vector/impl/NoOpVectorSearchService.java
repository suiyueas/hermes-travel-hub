package com.touristattraction.service.vector.impl;

import com.touristattraction.service.vector.VectorSearchService;
import com.touristattraction.service.vector.VectorDocument;
import com.touristattraction.service.vector.ScoredDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 向量检索空实现（本地开发模式）
 * 当 app.vector.enabled=false 或未配置时启用
 * 不连接ES，直接返回空结果或基于数据库的模糊查询兜底
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.vector.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpVectorSearchService implements VectorSearchService {

    @Override
    public List<ScoredDocument> similaritySearch(String query, int topK) {
        log.debug("向量检索未启用（本地模式），返回空结果。query={}, topK={}", query, topK);
        return Collections.emptyList();
    }

    @Override
    public List<ScoredDocument> similaritySearch(String query, int topK, String filterField, String filterValue) {
        log.debug("向量检索未启用（本地模式），返回空结果。query={}, filter={}:{}", query, filterField, filterValue);
        return Collections.emptyList();
    }

    @Override
    public void indexDocuments(List<VectorDocument> documents) {
        log.debug("向量检索未启用（本地模式），跳过索引构建。文档数量: {}", documents.size());
    }

    @Override
    public boolean indexExists() {
        log.debug("向量检索未启用（本地模式），返回索引不存在");
        return false;
    }

    @Override
    public void createIndex() {
        log.debug("向量检索未启用（本地模式），跳过索引创建");
    }

    @Override
    public long getDocumentCount() {
        log.debug("向量检索未启用（本地模式），返回文档数量为0");
        return 0;
    }
}
