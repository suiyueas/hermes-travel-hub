package com.touristattraction.service.impl;

import com.touristattraction.service.CitationLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 引用命中日志：每次 AI 回答里出现 [SPOT:id] 等标记，就在 rag_query_logs 留痕，
 * 便于统计"引用点击率"并在论文中说明来源可追溯。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CitationLogServiceImpl implements CitationLogService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void logCitations(Long userId, String queryText, List<Map<String, Object>> citations) {
        if (citations == null || citations.isEmpty()) return;
        String safeQuery = (queryText == null ? "" : queryText);
        if (safeQuery.length() > 480) safeQuery = safeQuery.substring(0, 480);

        for (Map<String, Object> citation : citations) {
            if (citation == null) continue;
            String type = String.valueOf(citation.get("type")).toLowerCase();
            String idStr = String.valueOf(citation.get("id"));
            Long entityId;
            try {
                entityId = Long.valueOf(idStr);
            } catch (NumberFormatException e) {
                continue;
            }
            Long docId = null;
            try {
                docId = jdbcTemplate.queryForObject(
                        "SELECT id FROM rag_documents WHERE doc_type = ? AND entity_id = ? LIMIT 1",
                        Long.class, type, entityId);
            } catch (Exception ignored) {
                // 知识库未同步该实体时仍记录引用文本
            }
            try {
                jdbcTemplate.update(
                        "INSERT INTO rag_query_logs (user_id, query_text, result_count, selected_doc_id, latency_ms) "
                                + "VALUES (?, ?, 1, ?, 0)",
                        userId, safeQuery + " [" + type.toUpperCase() + ":" + entityId + "]", docId);
            } catch (Exception e) {
                log.warn("记录引用命中失败: type={}, id={}", type, entityId, e);
            }
        }
    }
}
