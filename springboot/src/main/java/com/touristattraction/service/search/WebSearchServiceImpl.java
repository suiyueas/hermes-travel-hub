package com.touristattraction.service.search;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 网络搜索服务实现
 * 支持多种搜索API提供商（博查、百度、Bing等）
 */
@Slf4j
@Service
public class WebSearchServiceImpl implements WebSearchService {

    /** 熔断器注册中心（webSearch 实例配置见 application.yml） */
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @Value("${search.provider:none}")
    private String searchProvider;

    @Value("${search.api-key:}")
    private String apiKey;

    @Value("${search.base-url:}")
    private String baseUrl;

    @Value("${search.enabled:false}")
    private boolean enabled;

    private final WebClient webClient;

    public WebSearchServiceImpl(CircuitBreakerRegistry circuitBreakerRegistry) {
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        this.webClient = WebClient.builder()
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Override
    public WebSearchResult search(String query, int limit) {
        if (!enabled || !isAvailable()) {
            return WebSearchResult.builder()
                    .success(false)
                    .errorMessage("搜索服务未启用或配置不正确")
                    .query(query)
                    .items(Collections.emptyList())
                    .build();
        }

        long startTime = System.currentTimeMillis();

        // 用熔断器包裹真实搜索调用：付费搜索接口异常时快速失败，避免拖慢主流程
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("webSearch");
        try {
            List<WebSearchResult.SearchItem> items = cb.executeSupplier(() -> dispatchSearch(query, limit));

            long searchTime = System.currentTimeMillis() - startTime;

            return WebSearchResult.builder()
                    .items(items)
                    .totalResults(items.size())
                    .searchTimeMs(searchTime)
                    .query(query)
                    .success(true)
                    .build();

        } catch (CallNotPermittedException e) {
            log.warn("网络搜索服务熔断已打开，跳过搜索: query={}", query);
            return WebSearchResult.builder()
                    .success(false)
                    .errorMessage("搜索服务暂时不可用，请稍后重试")
                    .query(query)
                    .items(Collections.emptyList())
                    .searchTimeMs(System.currentTimeMillis() - startTime)
                    .build();
        } catch (Exception e) {
            log.error("网络搜索失败: query={}", query, e);
            return WebSearchResult.builder()
                    .success(false)
                    .errorMessage("搜索失败: " + e.getMessage())
                    .query(query)
                    .items(Collections.emptyList())
                    .searchTimeMs(System.currentTimeMillis() - startTime)
                    .build();
        }
    }

    /**
     * 根据提供商分发搜索请求（异常直接抛出，交由熔断器记录失败）
     */
    private List<WebSearchResult.SearchItem> dispatchSearch(String query, int limit) {
        switch (searchProvider.toLowerCase()) {
            case "tavily":
                return searchWithTavily(query, limit);
            case "bocha":
                return searchWithBocha(query, limit);
            case "bing":
                return searchWithBing(query, limit);
            default:
                log.warn("不支持的搜索提供商: {}", searchProvider);
                return Collections.emptyList();
        }
    }

    @Override
    public WebSearchResult searchTourism(String query, String city, int limit) {
        // 优化查询词，添加旅游相关关键词
        String optimizedQuery = buildTourismQuery(query, city);
        return search(optimizedQuery, limit);
    }

    @Override
    public boolean isAvailable() {
        if (!enabled || apiKey == null || apiKey.isEmpty()) {
            return false;
        }
        // Tavily不需要baseUrl，使用固定URL
        if ("tavily".equals(searchProvider.toLowerCase())) {
            return true;
        }
        return baseUrl != null && !baseUrl.isEmpty();
    }

    /**
     * 构建旅游优化查询词
     */
    private String buildTourismQuery(String query, String city) {
        StringBuilder sb = new StringBuilder(query);
        if (city != null && !city.isEmpty()) {
            sb.append(" ").append(city);
        }
        sb.append(" 旅游 景点 攻略 ").append(java.time.Year.now().getValue());
        return sb.toString();
    }

    /**
     * Tavily搜索API实现
     * 文档: https://docs.tavily.com/
     * 免费额度: 每月1000次搜索
     */
    private List<WebSearchResult.SearchItem> searchWithTavily(String query, int limit) {
        String url = "https://api.tavily.com/search";

        Map<String, Object> requestBody = Map.of(
                "query", query,
                "max_results", limit,
                "search_depth", "basic",
                "include_answer", true,
                "include_raw_content", false
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.post()
                .uri(url)
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(Duration.ofSeconds(15))
                .block();

        if (response == null || !response.containsKey("results")) {
            log.warn("Tavily搜索无结果: query={}", query);
            return Collections.emptyList();
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> results = (List<Map<String, Object>>) response.get("results");

        if (results == null) {
            return Collections.emptyList();
        }

        return results.stream()
                .limit(limit)
                .map(item -> WebSearchResult.SearchItem.builder()
                        .title((String) item.get("title"))
                        .url((String) item.get("url"))
                        .snippet((String) item.get("content"))
                        .source(extractSource((String) item.get("url")))
                        .score(item.get("score") != null ? (double) item.get("score") : 0.8)
                        .build())
                .toList();
    }

    /**
     * 博查搜索API实现
     * 文档: https://open.bochaai.com/
     */
    private List<WebSearchResult.SearchItem> searchWithBocha(String query, int limit) {
        String url = UriComponentsBuilder.fromUriString(baseUrl + "/web-search")
                .queryParam("count", limit)
                .toUriString();

        Map<String, Object> requestBody = Map.of(
                "query", query,
                "freshness", "noLimit",
                "summary", true
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.post()
                .uri(url)
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(Duration.ofSeconds(10))
                .block();

        if (response == null || !response.containsKey("data")) {
            return Collections.emptyList();
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> webPages = (List<Map<String, Object>>) data.get("webPages");

        if (webPages == null) {
            return Collections.emptyList();
        }

        return webPages.stream()
                .limit(limit)
                .map(page -> WebSearchResult.SearchItem.builder()
                        .title((String) page.get("name"))
                        .url((String) page.get("url"))
                        .snippet((String) page.get("snippet"))
                        .source(extractSource((String) page.get("url")))
                        .publishTime((String) page.get("dateLastCrawled"))
                        .score(0.8)
                        .build())
                .toList();
    }

    /**
     * Bing搜索API实现
     */
    private List<WebSearchResult.SearchItem> searchWithBing(String query, int limit) {
        String url = UriComponentsBuilder.fromUriString(baseUrl + "/bing/v7.0/search")
                .queryParam("q", query)
                .queryParam("count", limit)
                .queryParam("mkt", "zh-CN")
                .toUriString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.get()
                .uri(url)
                .header("Ocp-Apim-Subscription-Key", apiKey)
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(Duration.ofSeconds(10))
                .block();

        if (response == null || !response.containsKey("webPages")) {
            return Collections.emptyList();
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> webPages = (Map<String, Object>) response.get("webPages");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> value = (List<Map<String, Object>>) webPages.get("value");

        if (value == null) {
            return Collections.emptyList();
        }

        return value.stream()
                .limit(limit)
                .map(page -> WebSearchResult.SearchItem.builder()
                        .title((String) page.get("name"))
                        .url((String) page.get("url"))
                        .snippet((String) page.get("snippet"))
                        .source(extractSource((String) page.get("url")))
                        .score(0.8)
                        .build())
                .toList();
    }

    /**
     * 从URL提取来源
     */
    private String extractSource(String url) {
        if (url == null || url.isEmpty()) {
            return "未知来源";
        }
        try {
            String host = new java.net.URI(url).getHost();
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }
            return host;
        } catch (Exception e) {
            return "未知来源";
        }
    }
}