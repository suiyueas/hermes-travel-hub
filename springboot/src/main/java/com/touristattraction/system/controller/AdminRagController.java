package com.touristattraction.system.controller;

import com.touristattraction.entity.RagDocument;
import com.touristattraction.mapper.RagDocumentMapper;
import com.touristattraction.service.RagService;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端 — 知识库（RAG）管理
 *
 * 知识库文档由景点/美食/文化/游记等业务数据同步生成，
 * 本控制器提供查看、统计、手动同步与检索测试能力。
 */
@RestController
@RequestMapping("/api/admin/rag")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminRagController {

    private final RagDocumentMapper ragDocumentMapper;
    private final RagService ragService;

    /** 分页列出知识文档 */
    @GetMapping("/documents")
    public Result<Map<String, Object>> listDocuments(
            @RequestParam(required = false) String docType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        int size = Math.max(1, Math.min(pageSize, 100));
        int offset = (Math.max(1, pageNum) - 1) * size;
        List<RagDocument> rows = ragDocumentMapper.selectList(docType, keyword, offset, size);
        long total = ragDocumentMapper.countList(docType, keyword);
        Map<String, Object> data = new HashMap<>();
        data.put("records", rows);
        data.put("total", total);
        data.put("pageNum", pageNum);
        data.put("pageSize", size);
        return Result.success(data);
    }

    /** 按类型统计 */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> data = new HashMap<>();
        long total = ragDocumentMapper.countList(null, null);
        data.put("total", total);
        data.put("byType", ragDocumentMapper.countByType());
        return Result.success(data);
    }

    /** 全量同步（从业务数据重新生成缺失的知识文档） */
    @PostMapping("/sync")
    public Result<Map<String, Object>> syncAll() {
        long start = System.currentTimeMillis();
        Map<String, Integer> result = ragService.syncAllData();
        Map<String, Object> data = new HashMap<>();
        data.put("result", result);
        data.put("durationMs", System.currentTimeMillis() - start);
        return Result.success(data);
    }

    /** 同步单个实体（内容编辑后刷新对应知识文档） */
    @PostMapping("/sync/{docType}/{entityId}")
    public Result<Void> syncEntity(@PathVariable String docType, @PathVariable Long entityId) {
        ragService.syncEntity(docType, entityId);
        return Result.success();
    }

    /** 检索测试：返回命中文档与摘录回答 */
    @PostMapping("/search")
    public Result<Map<String, Object>> search(@RequestParam String query,
                                              @RequestParam(defaultValue = "5") int limit) {
        List<RagDocument> docs = ragService.searchWithScores(query, Math.max(1, Math.min(limit, 20)));
        Map<String, Object> data = new HashMap<>();
        data.put("documents", docs);
        data.put("count", docs.size());
        return Result.success(data);
    }
}
