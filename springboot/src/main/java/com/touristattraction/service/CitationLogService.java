package com.touristattraction.service;

import java.util.List;
import java.util.Map;

/**
 * AI 回答来源引用命中日志（写入 rag_query_logs）
 */
public interface CitationLogService {

    /**
     * @param queryText 用户原始提问
     * @param citations 引用列表，每项含 type(spot/food/culture) 与 id
     */
    void logCitations(Long userId, String queryText, List<Map<String, Object>> citations);
}
