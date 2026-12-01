package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.RagDocument;
import com.touristattraction.mapper.RagDocumentMapper;
import com.touristattraction.service.RagService;
import com.touristattraction.service.vector.VectorSearchService;
import com.touristattraction.service.vector.VectorDocument;
import com.touristattraction.service.vector.ScoredDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * RAG知识库服务实现
 * 使用MySQL全文检索作为基础，可扩展为向量检索
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagServiceImpl implements RagService {

    private final RagDocumentMapper ragDocumentMapper;
    private final ObjectMapper objectMapper;
    private final VectorSearchService vectorSearchService;

    @Override
    public List<RagDocument> search(String query, int limit) {
        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }
        try {
            // 1. 尝试向量检索（生产模式下使用ES，本地模式返回空）
            List<ScoredDocument> vectorResults = vectorSearchService.similaritySearch(query, limit);
            if (!vectorResults.isEmpty()) {
                // 将向量检索结果转换为RagDocument
                List<RagDocument> results = vectorResults.stream()
                        .map(this::convertScoredDocumentToRagDocument)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
                log.debug("向量检索成功: query={}, results={}", query, results.size());
                return results;
            }

            // 2. 向量检索无结果或未启用时，回退到 MySQL 全文检索（对英文有效，对中文常为 0）
            List<RagDocument> results = new ArrayList<>(ragDocumentMapper.searchByContent(query, limit));

            // 3. 中文兜底：默认全文索引按空格分词，中文无法命中，改用 LIKE 模糊检索。
            //    整句先查一次，再拆成关键词分别查，提升"杭州美食推荐"这类组合查询的召回率。
            if (results.size() < limit) {
                Set<Long> seen = results.stream().map(RagDocument::getId).collect(Collectors.toSet());
                appendUnique(results, ragDocumentMapper.searchByLike(query.trim(), limit), seen, limit);
                if (results.size() < limit) {
                    appendUnique(results, searchByKeywordsLike(query, limit - results.size()), seen, limit);
                }
            }

            return results.stream().limit(limit).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("RAG搜索失败: query={}", query, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<RagDocument> searchWithScores(String query, int limit) {
        List<RagDocument> docs = search(query, limit);
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase();
        for (RagDocument doc : docs) {
            if (doc.getScore() != null) continue;
            // MySQL 全文检索不返回分数：用关键词命中率做可解释的估算
            String text = ((doc.getTitle() == null ? "" : doc.getTitle()) + " " +
                    (doc.getContent() == null ? "" : doc.getContent()) + " " +
                    (doc.getSummary() == null ? "" : doc.getSummary())).toLowerCase();
            String[] terms = normalizedQuery.split("\\s+");
            int hit = 0;
            for (String term : terms) {
                if (term.length() >= 2 && text.contains(term)) hit++;
            }
            double score = terms.length == 0 ? 0 : (double) hit / terms.length;
            doc.setScore(Math.round(score * 100) / 100.0);
        }
        return docs;
    }

    @Override
    public List<RagDocument> searchByType(String docType, String query, int limit) {
        if (query == null || query.isBlank()) {
            return getHotDocuments(docType, limit);
        }
        try {
            return ragDocumentMapper.searchByType(docType, query, limit);
        } catch (Exception e) {
            log.error("RAG按类型搜索失败: docType={}, query={}", docType, query, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<RagDocument> getHotDocuments(String docType, int limit) {
        return ragDocumentMapper.selectHot(docType, limit);
    }

    @Override
    public RagDocument getDocumentByEntity(String docType, Long entityId) {
        return ragDocumentMapper.selectByEntity(docType, entityId);
    }

    @Override
    public Map<String, Integer> syncAllData() {
        Map<String, Integer> result = new HashMap<>();

        try {
            int spots = ragDocumentMapper.syncFromSpots();
            result.put("spots", spots);
            log.info("同步景点数据: {}条", spots);
        } catch (Exception e) {
            log.error("同步景点数据失败", e);
            result.put("spots", 0);
        }

        try {
            int foods = ragDocumentMapper.syncFromFoods();
            result.put("foods", foods);
            log.info("同步美食数据: {}条", foods);
        } catch (Exception e) {
            log.error("同步美食数据失败", e);
            result.put("foods", 0);
        }

        try {
            int cultures = ragDocumentMapper.syncFromCultures();
            result.put("cultures", cultures);
            log.info("同步文化数据: {}条", cultures);
        } catch (Exception e) {
            log.error("同步文化数据失败", e);
            result.put("cultures", 0);
        }

        try {
            int travelogues = ragDocumentMapper.syncFromTravelogues();
            result.put("travelogues", travelogues);
            log.info("同步游记数据: {}条", travelogues);
        } catch (Exception e) {
            log.error("同步游记数据失败", e);
            result.put("travelogues", 0);
        }

        // 同步到ES向量索引（如果启用）
        syncToVectorIndex();

        return result;
    }

    /**
     * 同步数据到ES向量索引
     */
    private void syncToVectorIndex() {
        try {
            // 检查ES索引是否存在，不存在则创建
            if (!vectorSearchService.indexExists()) {
                vectorSearchService.createIndex();
            }

            // 从MySQL读取所有文档并同步到ES
            List<RagDocument> allDocs = ragDocumentMapper.selectHot(null, 1000);
            if (allDocs.isEmpty()) {
                log.info("无需同步的文档");
                return;
            }

            List<VectorDocument> vectorDocs = allDocs.stream()
                    .map(this::convertRagDocumentToVectorDocument)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            vectorSearchService.indexDocuments(vectorDocs);
            log.info("同步到ES向量索引完成: 文档数量={}", vectorDocs.size());

        } catch (Exception e) {
            log.error("同步到ES向量索引失败", e);
        }
    }

    /**
     * 将RagDocument转换为VectorDocument
     */
    private VectorDocument convertRagDocumentToVectorDocument(RagDocument doc) {
        try {
            return VectorDocument.builder()
                    .id(doc.getId())
                    .docType(doc.getDocType())
                    .entityId(doc.getEntityId())
                    .title(doc.getTitle())
                    .content(doc.getContent())
                    .summary(doc.getSummary())
                    .tags(doc.getTags())
                    .rating(doc.getRating())
                    .viewCount(doc.getViewCount())
                    .favoriteCount(doc.getFavoriteCount())
                    .build();
        } catch (Exception e) {
            log.debug("转换RagDocument到VectorDocument失败: id={}", doc.getId(), e);
            return null;
        }
    }

    /**
     * 将ScoredDocument转换为RagDocument
     */
    private RagDocument convertScoredDocumentToRagDocument(ScoredDocument scored) {
        try {
            RagDocument doc = new RagDocument();
            doc.setId(scored.getId());
            doc.setDocType(scored.getDocType());
            doc.setEntityId(scored.getEntityId());
            doc.setTitle(scored.getTitle());
            doc.setContent(scored.getContent());
            doc.setSummary(scored.getSummary());
            doc.setScore(scored.getScore());
            doc.setIsActive(true);
            return doc;
        } catch (Exception e) {
            log.debug("转换ScoredDocument到RagDocument失败", e);
            return null;
        }
    }

    @Override
    public void syncEntity(String docType, Long entityId) {
        try {
            refreshEntityDocument(docType, entityId);
        } catch (Exception e) {
            log.error("同步实体失败: docType={}, entityId={}", docType, entityId, e);
        }
    }

    @Override
    public String buildRagContext(String query, int limit) {
        List<RagDocument> documents = search(query, limit);
        if (documents.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder("\n## 本地知识库片段（知识库增强）\n");
        sb.append("以下是检索到的真实本地内容；引用其中事实时请在段末使用对应来源标记。\n");
        for (RagDocument doc : documents) {
            String marker = sourceMarker(doc);
            sb.append(String.format("### %s %s\n", marker, doc.getTitle()));
            if (doc.getSummary() != null) {
                sb.append(doc.getSummary()).append("\n");
            }
            if (doc.getRating() != null) {
                sb.append(String.format("评分: %.1f\n", doc.getRating()));
            }
            if (doc.getTags() != null) {
                try {
                    List<String> tags = objectMapper.readValue(doc.getTags(), new TypeReference<>() {});
                    sb.append("标签: ").append(String.join("、", tags)).append("\n");
                } catch (Exception e) {
                    sb.append("标签: ").append(doc.getTags()).append("\n");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    /** 生成与前端引用 chip 一致的来源标记 */
    private String sourceMarker(RagDocument doc) {
        String type = doc.getDocType();
        Long id = doc.getEntityId();
        if (id == null) return "";
        if (type == null) return "[SPOT:" + id + "]";
        return switch (type) {
            case "food" -> "[FOOD:" + id + "]";
            case "culture" -> "[CULTURE:" + id + "]";
            case "travelogue" -> "[TRAVELOGE:" + id + "]";
            default -> "[SPOT:" + id + "]";
        };
    }

    @Override
    public String enhanceResponse(String query, String aiResponse) {
        if (query == null || aiResponse == null) {
            return aiResponse;
        }

        try {
            // 搜索相关知识
            List<RagDocument> documents = search(query, 3);
            if (documents.isEmpty()) {
                return aiResponse;
            }

            // 检查AI回复中是否包含关键事实
            StringBuilder enhanced = new StringBuilder(aiResponse);
            boolean hasEnhancement = false;

            for (RagDocument doc : documents) {
                // 如果AI回复中没有提到该文档的关键信息，补充说明
                if (doc.getSummary() != null && !aiResponse.contains(doc.getTitle())) {
                    if (!hasEnhancement) {
                        enhanced.append("\n\n---\n**补充信息**：\n");
                        hasEnhancement = true;
                    }
                    enhanced.append(String.format("- %s：%s\n", doc.getTitle(),
                            doc.getSummary().length() > 100 ?
                                    doc.getSummary().substring(0, 100) + "..." :
                                    doc.getSummary()));
                }
            }

            return enhanced.toString();
        } catch (Exception e) {
            log.warn("增强回复失败", e);
            return aiResponse;
        }
    }

    /**
     * 通过关键词匹配搜索（全文检索的补充）
     */
    /** 去重追加，最多保留 limit 条 */
    private void appendUnique(List<RagDocument> target, List<RagDocument> source,
                              Set<Long> seen, int limit) {
        if (source == null) return;
        for (RagDocument doc : source) {
            if (target.size() >= limit) break;
            if (doc.getId() != null && !seen.add(doc.getId())) continue;
            target.add(doc);
        }
    }

    /**
     * 中文关键词兜底检索：按标点/空格拆词，逐词 LIKE 模糊查询。
     * MySQL 默认全文索引不支持中文分词，这是中文召回的主要路径。
     */
    private List<RagDocument> searchByKeywordsLike(String query, int limit) {
        try {
            String[] keywords = query.split("[\\s,，、]+");
            List<RagDocument> results = new ArrayList<>();
            Set<Long> seen = new HashSet<>();
            for (String keyword : keywords) {
                if (keyword.length() < 2) continue;
                appendUnique(results, ragDocumentMapper.searchByLike(keyword, limit), seen, limit);
                if (results.size() >= limit) break;
            }
            return results;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /**
     * 按实体从源表 UPSERT 最新内容到知识库，并同步单篇向量索引。
     * 源实体不存在或未发布时，把已有文档置为失效，避免检索到过期内容。
     */
    private void refreshEntityDocument(String docType, Long entityId) {
        int rows = switch (docType) {
            case "spot" -> ragDocumentMapper.upsertSpot(entityId);
            case "food" -> ragDocumentMapper.upsertFood(entityId);
            case "culture" -> ragDocumentMapper.upsertCulture(entityId);
            case "travelogue" -> ragDocumentMapper.upsertTravelogue(entityId);
            default -> 0;
        };

        RagDocument doc = ragDocumentMapper.selectByEntity(docType, entityId);
        if (rows == 0) {
            if (doc != null && Boolean.TRUE.equals(doc.getIsActive())) {
                doc.setIsActive(false);
                ragDocumentMapper.update(doc);
                log.info("实体不可检索，已失效知识文档: type={}, id={}", docType, entityId);
            }
            return;
        }
        if (doc == null) {
            return;
        }
        VectorDocument vectorDoc = convertRagDocumentToVectorDocument(doc);
        if (vectorDoc != null) {
            try {
                vectorSearchService.indexDocuments(List.of(vectorDoc));
            } catch (Exception e) {
                log.warn("单篇文档同步向量索引失败: type={}, id={}", docType, entityId, e);
            }
        }
    }
}
