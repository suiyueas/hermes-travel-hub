package com.touristattraction.controller;

import com.touristattraction.entity.RagDocument;
import com.touristattraction.service.CitationLogService;
import com.touristattraction.service.RagService;
import com.touristattraction.system.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RAG知识库控制器
 * 提供知识库管理和查询接口
 */
@Tag(name = "RAG知识库", description = "检索增强生成知识库管理")
@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;
    private final CitationLogService citationLogService;

    @Operation(summary = "搜索知识库")
    @GetMapping("/search")
    public ResponseEntity<List<RagDocument>> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ragService.search(query, limit));
    }

    @Operation(summary = "按类型搜索")
    @GetMapping("/search/{docType}")
    public ResponseEntity<List<RagDocument>> searchByType(
            @PathVariable String docType,
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(ragService.searchByType(docType, query, limit));
    }

    @Operation(summary = "获取热门知识")
    @GetMapping("/hot/{docType}")
    public ResponseEntity<List<RagDocument>> getHotDocuments(
            @PathVariable String docType,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ragService.getHotDocuments(docType, limit));
    }

    @Operation(summary = "获取实体知识文档")
    @GetMapping("/entity/{docType}/{entityId}")
    public ResponseEntity<RagDocument> getDocumentByEntity(
            @PathVariable String docType,
            @PathVariable Long entityId) {
        return ResponseEntity.ok(ragService.getDocumentByEntity(docType, entityId));
    }

    @Operation(summary = "同步所有数据到知识库")
    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncAllData() {
        long startTime = System.currentTimeMillis();
        Map<String, Integer> syncResult = ragService.syncAllData();
        long duration = System.currentTimeMillis() - startTime;

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("syncResult", syncResult);
        result.put("durationMs", duration);
        result.put("message", String.format("同步完成，耗时%dms", duration));
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "同步单个实体")
    @PostMapping("/sync/{docType}/{entityId}")
    public ResponseEntity<Map<String, Object>> syncEntity(
            @PathVariable String docType,
            @PathVariable Long entityId) {
        ragService.syncEntity(docType, entityId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "同步完成");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "构建RAG上下文")
    @PostMapping("/context")
    public ResponseEntity<Map<String, Object>> buildRagContext(@RequestBody QueryRequest request) {
        String context = ragService.buildRagContext(request.getQuery(), request.getLimit());

        Map<String, Object> result = new HashMap<>();
        result.put("context", context);
        result.put("query", request.getQuery());
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "增强AI回复")
    @PostMapping("/enhance")
    public ResponseEntity<Map<String, Object>> enhanceResponse(@RequestBody EnhanceRequest request) {
        String enhanced = ragService.enhanceResponse(request.getQuery(), request.getAiResponse());

        Map<String, Object> result = new HashMap<>();
        result.put("original", request.getAiResponse());
        result.put("enhanced", enhanced);
        result.put("hasChanges", !enhanced.equals(request.getAiResponse()));
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "记录 AI 回答中的来源引用命中")
    @PostMapping("/citations/log")
    public ResponseEntity<Map<String, Object>> logCitations(@RequestBody CitationLogRequest request) {
        citationLogService.logCitations(SecurityUtil.getCurrentUserId(),
                request.getQueryText(), request.getCitations());
        return ResponseEntity.ok(Map.of("success", true));
    }

    @Data
    public static class CitationLogRequest {
        private String queryText;
        private List<Map<String, Object>> citations;
    }

    @Data
    public static class QueryRequest {
        private String query;
        private int limit = 5;
    }

    @Data
    public static class EnhanceRequest {
        private String query;
        private String aiResponse;
    }
}
