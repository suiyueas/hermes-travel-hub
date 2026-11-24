package com.touristattraction.config;

import com.touristattraction.service.RagService;
import com.touristattraction.service.vector.VectorSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 向量索引初始化CommandLineRunner
 * 当 app.vector.enabled=true 时，在应用启动时自动检查并创建ES索引
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.vector.enabled", havingValue = "true")
public class VectorSyncCommandLineRunner implements CommandLineRunner {

    private final VectorSearchService vectorSearchService;
    private final RagService ragService;

    @Value("${app.vector.elasticsearch.host:localhost}")
    private String esHost;

    @Value("${app.vector.elasticsearch.port:9200}")
    private int esPort;

    @Override
    public void run(String... args) throws Exception {
        log.info("=== 向量检索初始化开始 ===");
        log.info("ES连接地址: {}:{}", esHost, esPort);

        try {
            // 1. 检查ES索引是否存在
            boolean indexExists = vectorSearchService.indexExists();
            log.info("ES索引状态: {}", indexExists ? "已存在" : "不存在");

            // 2. 如果索引不存在，创建索引
            if (!indexExists) {
                log.info("正在创建ES索引...");
                vectorSearchService.createIndex();
                log.info("ES索引创建成功");
            }

            // 3. 检查索引文档数量
            long docCount = vectorSearchService.getDocumentCount();
            log.info("当前ES索引文档数量: {}", docCount);

            // 4. 如果索引为空，触发全量同步
            if (docCount == 0) {
                log.info("ES索引为空，开始全量数据同步...");
                var syncResult = ragService.syncAllData();
                log.info("全量数据同步完成: {}", syncResult);
            }

            log.info("=== 向量检索初始化完成 ===");

        } catch (Exception e) {
            log.error("向量检索初始化失败", e);
            log.warn("应用将继续启动，但向量检索功能可能不可用");
        }
    }
}
