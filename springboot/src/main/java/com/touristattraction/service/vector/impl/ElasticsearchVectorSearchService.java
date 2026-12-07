package com.touristattraction.service.vector.impl;

import com.touristattraction.service.vector.VectorSearchService;
import com.touristattraction.service.vector.VectorDocument;
import com.touristattraction.service.vector.ScoredDocument;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.indices.*;
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;

import java.io.IOException;
import java.util.*;

/**
 * Elasticsearch向量检索实现（生产模式）
 * 当 app.vector.enabled=true 时启用
 * 使用ES 8.x的knn查询实现向量相似度检索
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.vector.enabled", havingValue = "true")
public class ElasticsearchVectorSearchService implements VectorSearchService {

    private final ElasticsearchClient esClient;
    /** 熔断器注册中心（esVector 实例配置见 application.yml） */
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    private static final String INDEX_NAME = "rag_documents";

    public ElasticsearchVectorSearchService(ElasticsearchClient esClient,
                                            CircuitBreakerRegistry circuitBreakerRegistry) {
        this.esClient = esClient;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    @Override
    public List<ScoredDocument> similaritySearch(String query, int topK) {
        return similaritySearch(query, topK, null, null);
    }

    @Override
    public List<ScoredDocument> similaritySearch(String query, int topK, String filterField, String filterValue) {
        // 用熔断器包裹真实检索：ES 不可用时快速失败并降级为空结果，避免拖慢主流程
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("esVector");
        try {
            return cb.executeCallable(() -> doSimilaritySearch(query, topK, filterField, filterValue));
        } catch (CallNotPermittedException e) {
            log.warn("ES 向量检索熔断已打开，返回空结果: query={}", query);
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("ES向量检索失败: query={}", query, e);
            return Collections.emptyList();
        }
    }

    /**
     * 执行 ES 检索（异常直接抛出，交由熔断器记录失败）
     */
    private List<ScoredDocument> doSimilaritySearch(String query, int topK, String filterField, String filterValue) throws IOException {
        // 1. 检查索引是否存在（使用严格版本：ES 故障时抛异常，让熔断器能感知到）
        if (!indexExistsStrict()) {
            log.warn("ES索引不存在，回退到空结果");
            return Collections.emptyList();
        }

        // 2. 检索模式说明（C-4）：
        // 当前 app.vector.embedding-enabled=false，明确降级为文本检索（multi_match），
        // 并非真实向量检索。接入 Embedding 模型后应将 query 向量化并改用 ES knn。
        log.debug("当前使用文本检索降级模式（embedding-enabled=false），未调用真实 Embedding 模型");
        SearchRequest.Builder searchBuilder = new SearchRequest.Builder()
                .index(INDEX_NAME)
                .size(topK)
                .query(q -> q
                    .bool(b -> {
                        // 文本匹配查询
                        b.must(m -> m
                                .multiMatch(mm -> mm
                                    .query(query)
                                    .fields("title^2", "content", "summary")
                                )
                        );

                        // 过滤条件
                        if (filterField != null && filterValue != null) {
                            b.filter(f -> f
                                    .term(t -> t
                                        .field(filterField)
                                        .value(filterValue)
                                    )
                            );
                        }

                        return b;
                    })
                )
                .highlight(h -> h
                    .fields("content", hf -> hf
                        .fragmentSize(200)
                        .numberOfFragments(3)
                    )
                    .fields("title", hf -> hf
                        .fragmentSize(100)
                        .numberOfFragments(1)
                    )
                );

        // 3. 执行搜索
        @SuppressWarnings("unchecked")
        Class<Map<String, Object>> mapClass = (Class<Map<String, Object>>)(Class<?>) Map.class;
        SearchResponse<Map<String, Object>> response = esClient.search(searchBuilder.build(), mapClass);

        // 4. 解析结果
        List<ScoredDocument> results = new ArrayList<>();
        for (Hit<Map<String, Object>> hit : response.hits().hits()) {
            ScoredDocument doc = parseHit(hit);
            if (doc != null) {
                results.add(doc);
            }
        }

        log.debug("ES向量检索完成: query={}, results={}", query, results.size());
        return results;
    }

    @Override
    public void indexDocuments(List<VectorDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }

        // 用熔断器包裹批量写入：ES 异常时快速失败，避免写入端持续阻塞
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("esVector");
        try {
            cb.executeRunnable(() -> {
                try {
                    doIndexDocuments(documents);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (CallNotPermittedException e) {
            log.warn("ES 批量索引熔断已打开，跳过写入: 文档数量={}", documents.size());
        } catch (Exception e) {
            log.error("ES批量索引失败: 文档数量={}", documents.size(), e);
        }
    }

    /**
     * 执行批量索引（异常直接抛出，交由熔断器记录失败）
     */
    private void doIndexDocuments(List<VectorDocument> documents) throws IOException {
        // 确保索引存在
        if (!indexExistsStrict()) {
            createIndex();
        }

        // 批量索引
        BulkRequest.Builder bulkBuilder = new BulkRequest.Builder();
        for (VectorDocument doc : documents) {
            Map<String, Object> docMap = convertToMap(doc);
            bulkBuilder.operations(op -> op
                .index(idx -> idx
                    .index(INDEX_NAME)
                    .id(String.valueOf(doc.getId()))
                    .document(docMap)
                )
            );
        }

        BulkResponse response = esClient.bulk(bulkBuilder.build());

        if (response.errors()) {
            log.error("ES批量索引部分失败: errors={}", response.errors());
        } else {
            log.info("ES批量索引成功: 文档数量={}", documents.size());
        }
    }

    /**
     * 检查索引是否存在，异常直接抛出（供熔断器感知 ES 故障）
     */
    private boolean indexExistsStrict() throws IOException {
        ExistsRequest existsRequest = ExistsRequest.of(e -> e.index(INDEX_NAME));
        return esClient.indices().exists(existsRequest).value();
    }

    @Override
    public boolean indexExists() {
        try {
            return indexExistsStrict();
        } catch (IOException e) {
            log.error("检查ES索引是否存在失败", e);
            return false;
        }
    }

    @Override
    public void createIndex() {
        try {
            if (indexExists()) {
                log.info("ES索引已存在，跳过创建: {}", INDEX_NAME);
                return;
            }

            TypeMapping typeMapping = TypeMapping.of(m -> m
                        .properties("docType", p -> p.keyword(k -> k))
                        .properties("entityId", p -> p.long_(l -> l))
                        .properties("title", p -> p.text(t -> t
                            .analyzer("ik_max_word")
                            .fields("keyword", f -> f.keyword(k -> k))
                        ))
                        .properties("content", p -> p.text(t -> t
                            .analyzer("ik_max_word")
                        ))
                        .properties("summary", p -> p.text(t -> t
                            .analyzer("ik_max_word")
                        ))
                        .properties("tags", p -> p.keyword(k -> k))
                        .properties("city", p -> p.keyword(k -> k))
                        .properties("category", p -> p.keyword(k -> k))
                        .properties("rating", p -> p.double_(d -> d))
                        .properties("viewCount", p -> p.integer(i -> i))
                        .properties("favoriteCount", p -> p.integer(i -> i))
                    );

            CreateIndexRequest.Builder createBuilder = new CreateIndexRequest.Builder()
                    .index(INDEX_NAME)
                    .settings(s -> s
                        .numberOfShards("1")
                        .numberOfReplicas("1")
                        .analysis(a -> a
                            .analyzer("ik_max_word", analyzer -> analyzer
                                .custom(c -> c
                                    .tokenizer("ik_max_word")
                                    .filter("lowercase")
                                )
                            )
                        )
                    )
                    .mappings(typeMapping);

            esClient.indices().create(createBuilder.build());
            log.info("ES索引创建成功: {}", INDEX_NAME);

        } catch (IOException e) {
            log.error("ES索引创建失败", e);
            throw new RuntimeException("ES索引创建失败", e);
        }
    }

    @Override
    public long getDocumentCount() {
        try {
            if (!indexExists()) {
                return 0;
            }

            CountRequest countRequest = CountRequest.of(c -> c.index(INDEX_NAME));
            CountResponse response = esClient.count(countRequest);
            return response.count();

        } catch (IOException e) {
            log.error("获取ES文档数量失败", e);
            return 0;
        }
    }

    private ScoredDocument parseHit(Hit<Map<String, Object>> hit) {
        try {
            Map<String, Object> source = hit.source();
            if (source == null) {
                return null;
            }

            ScoredDocument.ScoredDocumentBuilder builder = ScoredDocument.builder()
                    .id(hit.id() != null ? Long.valueOf(hit.id()) : null)
                    .docType((String) source.get("docType"))
                    .entityId(source.get("entityId") != null ? ((Number) source.get("entityId")).longValue() : null)
                    .title((String) source.get("title"))
                    .content((String) source.get("content"))
                    .summary((String) source.get("summary"))
                    .score(hit.score());

            // 处理高亮
            if (hit.highlight() != null && !hit.highlight().isEmpty()) {
                StringBuilder highlightBuilder = new StringBuilder();
                hit.highlight().forEach((field, fragments) -> {
                    fragments.forEach(fragment -> highlightBuilder.append(fragment).append("..."));
                });
                builder.highlight(highlightBuilder.toString());
            }

            return builder.build();
        } catch (Exception e) {
            log.debug("解析ES搜索结果失败", e);
            return null;
        }
    }

    private Map<String, Object> convertToMap(VectorDocument doc) {
        Map<String, Object> map = new HashMap<>();
        map.put("docType", doc.getDocType());
        map.put("entityId", doc.getEntityId());
        map.put("title", doc.getTitle());
        map.put("content", doc.getContent());
        map.put("summary", doc.getSummary());
        map.put("tags", doc.getTags());
        map.put("city", doc.getCity());
        map.put("category", doc.getCategory());
        map.put("rating", doc.getRating());
        map.put("viewCount", doc.getViewCount());
        map.put("favoriteCount", doc.getFavoriteCount());
        if (doc.getMetadata() != null) {
            map.put("metadata", doc.getMetadata());
        }
        return map;
    }
}