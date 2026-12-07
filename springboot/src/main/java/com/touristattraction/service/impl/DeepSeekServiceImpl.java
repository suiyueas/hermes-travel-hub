package com.touristattraction.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.system.config.DeepSeekConfig;
import com.touristattraction.system.exception.BusinessException;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.reactor.bulkhead.operator.BulkheadOperator;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * DeepSeek AI 服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeepSeekServiceImpl implements DeepSeekService {

    private final DeepSeekConfig deepSeekConfig;
    private final RedisTemplate<String, Object> redisTemplate;
    /** 熔断器注册中心（deepseek 实例配置见 application.yml） */
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    /** 舱壁注册中心：限制同时进行的 AI 调用数（deepseek 实例配置见 application.yml） */
    private final BulkheadRegistry bulkheadRegistry;

    @Value("${ai.cache.enabled:true}")
    private boolean cacheEnabled;

    @Value("${ai.cache.ttl-minutes:5}")
    private long cacheTtlMinutes;

    @Value("${ai.cache.max-chars:6000}")
    private int cacheMaxChars;

    // Token使用统计
    private final AtomicInteger totalPromptTokens = new AtomicInteger(0);
    private final AtomicInteger totalCompletionTokens = new AtomicInteger(0);

    /**
     * 流式调用整体超时上限。
     * <p>取值须 ≥ 调用方 SseEmitter 超时上限（本项目最大为 TripServiceImpl 的 300s），
     * 否则会截断前端仍在等待的正常长回答；同时保证挂死的连接必然产生超时异常，
     * 能被熔断器计入失败率，而不是永远静默。
     */
    private static final Duration STREAM_TIMEOUT = Duration.ofSeconds(300);

    /**
     * 打印熔断器开闭与拒绝调用日志：熔断一旦发生必须能在日志里直接看到，
     * 否则只能靠 actuator health 被动发现，线上难以定位“为什么突然一直提示服务不可用”
     */
    @PostConstruct
    public void logCircuitBreakerEvents() {
        deepSeekCircuitBreaker().getEventPublisher()
                .onStateTransition(event -> {
                    var transition = event.getStateTransition();
                    log.warn("DeepSeek 熔断器状态迁移: {} -> {}", transition.getFromState(), transition.getToState());
                })
                .onFailureRateExceeded(event -> log.warn("DeepSeek 熔断器失败率超阈值: {}%", event.getFailureRate()))
                .onSlowCallRateExceeded(event -> log.warn("DeepSeek 熔断器慢调用率超阈值: {}%", event.getSlowCallRate()))
                .onCallNotPermitted(event -> log.warn("DeepSeek 熔断器处于打开状态，调用被拒绝"));
    }

    private WebClient getWebClient() {
        return WebClient.builder()
                .baseUrl(deepSeekConfig.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + deepSeekConfig.getApiKey())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024))
                .build();
    }

    @Override
    public String chat(String prompt) {
        String model = deepSeekConfig.getDefaultModel();
        String key = cacheKey(model, prompt);
        String cached = getCached(key);
        // 缓存命中不进熔断器：缓存并没有真实调用上游，计入成功率会稀释真实失败率（与流式路径口径保持一致）
        if (cached != null) return cached;
        try {
            // 舱壁在外层：并发已满时先拒绝，不会占用熔断器的调用名额
            String answer = deepSeekBulkhead().executeSupplier(
                    () -> deepSeekCircuitBreaker().executeSupplier(() -> callModel(model, prompt, false)));
            putCached(key, answer, prompt);
            return answer;
        } catch (BulkheadFullException e) {
            log.warn("DeepSeek chat 并发已满，直接降级");
            return degrade(key);
        } catch (CallNotPermittedException e) {
            log.warn("DeepSeek chat 熔断打开，直接降级");
            return degrade(key);
        } catch (Exception e) {
            log.warn("DeepSeek chat 调用失败（{}）", e.getMessage());
            return degrade(key);
        }
    }

    @Override
    public String reasoning(String prompt) {
        String model = deepSeekConfig.getReasoningModel();
        String key = cacheKey(model, prompt);
        String cached = getCached(key);
        // 缓存命中不进熔断器（同 chat）
        if (cached != null) return cached;
        try {
            String answer = deepSeekBulkhead().executeSupplier(
                    () -> deepSeekCircuitBreaker().executeSupplier(() -> callModel(model, prompt, true)));
            putCached(key, answer, prompt);
            return answer;
        } catch (BulkheadFullException e) {
            log.warn("DeepSeek reasoning 并发已满，直接降级");
            return degrade(key);
        } catch (CallNotPermittedException e) {
            log.warn("DeepSeek reasoning 熔断打开，直接降级");
            return degrade(key);
        } catch (Exception e) {
            log.warn("DeepSeek reasoning 调用失败（{}）", e.getMessage());
            return degrade(key);
        }
    }

    /**
     * 降级返回：优先复用缓存答案，无缓存则返回友好提示，避免把异常抛给上层
     */
    private String degrade(String key) {
        String cached = getCached(key);
        return cached != null ? cached : "AI 服务暂时不可用，请稍后重试";
    }

    @Override
    public void streamChat(String prompt, SseEmitter emitter) {
        String model = deepSeekConfig.getDefaultModel();
        String key = cacheKey(model, prompt);
        String cached = getCached(key);
        if (cached != null) {
            emitCached(emitter, cached, null, null);
            return;
        }
        streamCallModel(model, prompt, false, emitter, key, prompt);
    }

    @Override
    public void streamChat(List<Map<String, String>> messages, SseEmitter emitter,
                           Consumer<String> onContent, Consumer<String> onComplete) {
        String model = deepSeekConfig.getDefaultModel();
        String requestText = messagesText(messages);
        String key = cacheKey(model, requestText);
        String cached = getCached(key);
        if (cached != null) {
            emitCached(emitter, cached, onContent, onComplete);
            return;
        }
        Consumer<String> wrapped = full -> {
            putCached(key, full, requestText);
            if (onComplete != null) onComplete.accept(full);
            else emitter.complete();
        };
        streamCallModel(model, messages, false, emitter, onContent, wrapped);
    }

    @Override
    public void streamReasoning(String prompt, SseEmitter emitter) {
        String model = deepSeekConfig.getReasoningModel();
        String key = cacheKey(model, prompt);
        String cached = getCached(key);
        if (cached != null) {
            emitCached(emitter, cached, null, null);
            return;
        }
        streamCallModel(model, prompt, true, emitter, key, prompt);
    }

    @Override
    public void streamReasoningWithCollect(String prompt, SseEmitter emitter,
                                           Consumer<String> onChunk, Consumer<String> onComplete) {
        String model = deepSeekConfig.getReasoningModel();
        String key = cacheKey(model, prompt);
        String cached = getCached(key);
        if (cached != null) {
            emitCached(emitter, cached, onChunk, onComplete);
            return;
        }
        Consumer<String> wrapped = full -> {
            putCached(key, full, prompt);
            if (onComplete != null) onComplete.accept(full);
            else emitter.complete();
        };
        streamCallModelWithCollect(model, prompt, true, emitter, onChunk, wrapped);
    }

    /** 相同请求 5 分钟命中缓存，直接回传完整答案，不再调用付费 API */
    private String cacheKey(String model, String requestText) {
        return "ai-cache:" + model + ":" + DigestUtils.md5DigestAsHex(requestText.getBytes(StandardCharsets.UTF_8));
    }

    private String messagesText(List<Map<String, String>> messages) {
        if (messages == null) return "";
        StringBuilder sb = new StringBuilder();
        for (Map<String, String> msg : messages) {
            sb.append(msg.getOrDefault("role", "")).append(':')
              .append(msg.getOrDefault("content", "")).append('\n');
        }
        return sb.toString();
    }

    private boolean cacheable(String requestText) {
        return cacheEnabled && requestText != null && requestText.length() <= cacheMaxChars;
    }

    private String getCached(String key) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            return value instanceof String s && !s.isBlank() ? s : null;
        } catch (Exception e) {
            log.debug("读取 AI 缓存失败", e);
            return null;
        }
    }

    private void putCached(String key, String answer, String requestText) {
        if (!cacheable(requestText) || answer == null || answer.isBlank()) return;
        try {
            redisTemplate.opsForValue().set(key, answer, Duration.ofMinutes(cacheTtlMinutes));
        } catch (Exception e) {
            log.debug("写入 AI 缓存失败", e);
        }
    }

    private void emitCached(SseEmitter emitter, String answer,
                            Consumer<String> onContent, Consumer<String> onComplete) {
        log.debug("AI 缓存命中: {}", answer.length());
        if (onContent != null) onContent.accept(answer);
        if (onComplete != null) {
            onComplete.accept(answer);
        } else {
            try {
                emitter.send(SseEmitter.event().data(answer));
                emitter.complete();
            } catch (Exception e) {
                log.warn("缓存响应发送失败", e);
            }
        }
    }

    private String callModel(String model, String prompt, boolean reasoning) {
        try {
            Map<String, Object> body = buildRequestBody(model, prompt, reasoning, false);
            Map<String, Object> response = getWebClient()
                    .post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(deepSeekConfig.getTimeout()))
                    .block();

            if (response != null && response.containsKey("choices")) {
                var choices = (java.util.List<?>) response.get("choices");
                if (!choices.isEmpty()) {
                    var choice = (Map<?, ?>) choices.get(0);
                    var message = (Map<?, ?>) choice.get("message");
                    // 捕获token使用情况
                    captureTokenUsage(response);
                    return (String) message.get("content");
                }
            }
            throw new BusinessException("AI 返回结果为空");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("DeepSeek 调用失败", e);
            throw new BusinessException("AI 服务暂时不可用，请稍后重试");
        }
    }

    /**
     * 从API响应中捕获token使用情况
     */
    private void captureTokenUsage(Map<String, Object> response) {
        try {
            if (response.containsKey("usage")) {
                var usage = (Map<?, ?>) response.get("usage");
                if (usage.containsKey("prompt_tokens")) {
                    int promptTokens = ((Number) usage.get("prompt_tokens")).intValue();
                    totalPromptTokens.addAndGet(promptTokens);
                }
                if (usage.containsKey("completion_tokens")) {
                    int completionTokens = ((Number) usage.get("completion_tokens")).intValue();
                    totalCompletionTokens.addAndGet(completionTokens);
                }
            }
        } catch (Exception e) {
            log.debug("捕获token使用情况失败", e);
        }
    }

    @Override
    public Map<String, Integer> getTokenUsage() {
        return Map.of(
            "promptTokens", totalPromptTokens.get(),
            "completionTokens", totalCompletionTokens.get(),
            "totalTokens", totalPromptTokens.get() + totalCompletionTokens.get()
        );
    }

    private void streamCallModel(String model, List<Map<String, String>> messages, boolean reasoning,
                                 SseEmitter emitter, Consumer<String> onContent, Consumer<String> onComplete) {
        try {
            Map<String, Object> body = buildRequestBody(model, messages, reasoning, true);
            StringBuilder fullContent = new StringBuilder();

            Flux<ServerSentEvent<String>> flux = getWebClient()
                    .post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                    // 流中途的 {"error":...} 事件没有 choices，会被 extractContent 静默丢弃：
                    // 在这里转成异常，前端才能收到错误提示，熔断器也才会记为失败
                    .map(this::failOnStreamError)
                    // 流式整体超时：挂死的连接也会走 error 回调，前端能收到错误提示，熔断器也能计入失败率
                    .timeout(STREAM_TIMEOUT)
                    // 熔断器必须包在 timeout 外层，超时异常才会被计入失败率
                    .transform(CircuitBreakerOperator.of(deepSeekCircuitBreaker()))
                    // 舱壁放在熔断器外层：并发已满时先拒绝，不会占用熔断器的调用名额
                    .transform(BulkheadOperator.of(deepSeekBulkhead()));

            Disposable subscription = flux.subscribe(
                    event -> {
                        try {
                            String data = event.data();
                            if (data == null) return;
                            if ("[DONE]".equals(data.trim())) {
                                // 流结束，触发完成回调；回调失败必须显式告知前端，否则会被当成正常结束
                                try {
                                    if (onComplete != null) {
                                        onComplete.accept(fullContent.toString());
                                    } else {
                                        emitter.complete();
                                    }
                                } catch (Exception e) {
                                    log.error("AI 流完成回调失败", e);
                                    sendStreamError(emitter, "AI 服务暂时不可用，请稍后重试");
                                    try { emitter.complete(); } catch (Exception ignored) {}
                                }
                                return;
                            }
                            String content = extractContent(data);
                            if (content != null) {
                                fullContent.append(content);
                                if (onContent != null) {
                                    onContent.accept(content);
                                } else {
                                    // 没有自定义 onContent 回调时，直接通过 emitter 发送原始内容
                                    emitter.send(SseEmitter.event().data(content));
                                }
                            }
                        } catch (Exception e) {
                            log.warn("SSE 发送异常", e);
                        }
                    },
                    error -> {
                        log.error("SSE 流异常", error);
                        // 统一向前端推送错误提示：熔断打开或并发已满给繁忙提示，其余错误（429/500/网络中断/超时）
                        // 也不能只 complete，否则前端会把截断当成正常结束
                        sendStreamError(emitter, error instanceof CallNotPermittedException
                                || error instanceof BulkheadFullException
                                ? "AI 服务繁忙，请稍后重试"
                                : "AI 服务暂时不可用，请稍后重试");
                        try { emitter.complete(); } catch (Exception ignored) {}
                    },
                    () -> {
                        // flux 自然完成时的兜底（onComplete 回调已处理正常完成，此处仅处理异常/空流情况）
                        try { emitter.complete(); } catch (Exception ignored) {}
                    }
            );
            // 客户端 SseEmitter 超时后立即取消上游订阅，避免继续向已断开的连接拉取付费 token
            emitter.onTimeout(subscription::dispose);
        } catch (Exception e) {
            log.error("SSE 流式调用失败", e);
            try { emitter.complete(); } catch (Exception ignored) {}
        }
    }

    private void streamCallModel(String model, String prompt, boolean reasoning, SseEmitter emitter,
                                 String cacheKey, String requestText) {
        try {
            Map<String, Object> body = buildRequestBody(model, prompt, reasoning, true);
            StringBuilder fullContent = new StringBuilder();

            Flux<ServerSentEvent<String>> flux = getWebClient()
                    .post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                    // 流中途的 {"error":...} 事件没有 choices，会被 extractContent 静默丢弃：
                    // 在这里转成异常，前端才能收到错误提示，熔断器也才会记为失败
                    .map(this::failOnStreamError)
                    // 流式整体超时：挂死的连接也会走 error 回调，前端能收到错误提示，熔断器也能计入失败率
                    .timeout(STREAM_TIMEOUT)
                    // 熔断器必须包在 timeout 外层，超时异常才会被计入失败率
                    .transform(CircuitBreakerOperator.of(deepSeekCircuitBreaker()))
                    // 舱壁放在熔断器外层：并发已满时先拒绝，不会占用熔断器的调用名额
                    .transform(BulkheadOperator.of(deepSeekBulkhead()));

            Disposable subscription = flux.subscribe(
                    event -> {
                        try {
                            String data = event.data();
                            if (data == null) return;
                            if ("[DONE]".equals(data.trim())) {
                                putCached(cacheKey, fullContent.toString(), requestText);
                                emitter.complete();
                                return;
                            }
                            String content = extractContent(data);
                            if (content != null) {
                                fullContent.append(content);
                                emitter.send(SseEmitter.event().data(content));
                            }
                        } catch (Exception e) {
                            log.warn("SSE 发送异常", e);
                        }
                    },
                    error -> {
                        log.error("SSE 流异常", error);
                        // 统一向前端推送错误提示：熔断打开或并发已满给繁忙提示，其余错误（429/500/网络中断/超时）
                        // 也不能只 complete，否则前端会把截断当成正常结束
                        sendStreamError(emitter, error instanceof CallNotPermittedException
                                || error instanceof BulkheadFullException
                                ? "AI 服务繁忙，请稍后重试"
                                : "AI 服务暂时不可用，请稍后重试");
                        try { emitter.complete(); } catch (Exception ignored) {}
                    },
                    () -> {
                        // 只有 [DONE] 分支才写缓存：这里的兜底完成不能写，
                        // 否则服务端没发 [DONE] 就断开时，会把半截答案缓存 5 分钟
                        try { emitter.complete(); } catch (Exception ignored) {}
                    }
            );
            // 客户端 SseEmitter 超时后立即取消上游订阅，避免继续向已断开的连接拉取付费 token
            emitter.onTimeout(subscription::dispose);
        } catch (Exception e) {
            log.error("SSE 流式调用失败", e);
            try { emitter.complete(); } catch (Exception ignored) {}
        }
    }

    /**
     * 流式调用 + 收集完整内容
     * 推送 {"type":"content","text":"..."} 格式的增量内容
     * 流完成后回调 onComplete 传入完整响应
     */
    private void streamCallModelWithCollect(String model, String prompt, boolean reasoning,
                                            SseEmitter emitter, Consumer<String> onChunk, Consumer<String> onComplete) {
        try {
            Map<String, Object> body = buildRequestBody(model, prompt, reasoning, true);
            StringBuilder fullContent = new StringBuilder();

            Flux<ServerSentEvent<String>> flux = getWebClient()
                    .post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                    // 流中途的 {"error":...} 事件没有 choices，会被 extractContent 静默丢弃：
                    // 在这里转成异常，前端才能收到错误提示，熔断器也才会记为失败
                    .map(this::failOnStreamError)
                    // 流式整体超时：挂死的连接也会走 error 回调，前端能收到错误提示，熔断器也能计入失败率
                    .timeout(STREAM_TIMEOUT)
                    // 熔断器必须包在 timeout 外层，超时异常才会被计入失败率
                    .transform(CircuitBreakerOperator.of(deepSeekCircuitBreaker()))
                    // 舱壁放在熔断器外层：并发已满时先拒绝，不会占用熔断器的调用名额
                    .transform(BulkheadOperator.of(deepSeekBulkhead()));

            Disposable subscription = flux.subscribe(
                    event -> {
                        try {
                            String data = event.data();
                            if (data == null) return;
                            if ("[DONE]".equals(data.trim())) {
                                // 流结束，触发完成回调；回调失败必须显式告知前端，否则会被当成正常结束
                                try {
                                    onComplete.accept(fullContent.toString());
                                } catch (Exception e) {
                                    log.error("AI 流完成回调失败", e);
                                    sendStreamError(emitter, "AI 服务暂时不可用，请稍后重试");
                                    try { emitter.complete(); } catch (Exception ignored) {}
                                }
                                return;
                            }
                            String content = extractContent(data);
                            if (content != null) {
                                fullContent.append(content);
                                // 推送增量内容给前端（供实时显示）
                                if (onChunk != null) {
                                    onChunk.accept(content);
                                }
                            }
                        } catch (Exception e) {
                            log.warn("SSE 发送异常", e);
                        }
                    },
                    error -> {
                        log.error("SSE 流异常", error);
                        // 统一向前端推送错误提示：熔断打开或并发已满给繁忙提示，其余错误（429/500/网络中断/超时）
                        // 也不能只 complete，否则前端会把截断当成正常结束
                        sendStreamError(emitter, error instanceof CallNotPermittedException
                                || error instanceof BulkheadFullException
                                ? "AI 服务繁忙，请稍后重试"
                                : "AI 服务暂时不可用，请稍后重试");
                        try { emitter.complete(); } catch (Exception ignored) {}
                    },
                    () -> {
                        // 确保 emitter 被关闭（如果上面 onComplete 没关则这里关）
                        try { emitter.complete(); } catch (Exception ignored) {}
                    }
            );
            // 客户端 SseEmitter 超时后立即取消上游订阅，避免继续向已断开的连接拉取付费 token
            emitter.onTimeout(subscription::dispose);
        } catch (Exception e) {
            log.error("SSE 流式调用失败", e);
            try { emitter.complete(); } catch (Exception ignored) {}
        }
    }

    private Map<String, Object> buildRequestBody(String model, List<Map<String, String>> messages, boolean reasoning, boolean stream) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("model", model);
        body.put("stream", stream);
        body.put("max_tokens", deepSeekConfig.getMaxTokens());
        body.put("messages", messages);
        // DeepSeek reasoner 模型通过模型名区分，不需要额外参数
        return body;
    }

    private Map<String, Object> buildRequestBody(String model, String prompt, boolean reasoning, boolean stream) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("model", model);
        body.put("stream", stream);
        body.put("max_tokens", deepSeekConfig.getMaxTokens());

        Map<String, String> message = new java.util.HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        body.put("messages", java.util.List.of(message));

        // DeepSeek reasoner 模型通过模型名区分，不需要额外参数

        return body;
    }

    /**
     * 获取 deepseek 熔断器实例（SSE 流式调用与同步调用共用同一个熔断器）
     */
    private CircuitBreaker deepSeekCircuitBreaker() {
        return circuitBreakerRegistry.circuitBreaker("deepseek");
    }

    /**
     * 获取 deepseek 舱壁实例（同步调用与 SSE 流式共用同一个舱壁，限制同时进行的 AI 调用数）
     */
    private Bulkhead deepSeekBulkhead() {
        return bulkheadRegistry.bulkhead("deepseek");
    }

    /**
     * 向 SSE 客户端推送错误提示（熔断打开或流异常时使用，避免前端流静默中断）
     * <p>用 ObjectMapper 序列化，避免手工拼接 JSON 在消息含引号、换行、反斜杠时产生非法 JSON
     */
    private void sendStreamError(SseEmitter emitter, String message) {
        try {
            String errJson = jsonMapper.writeValueAsString(Map.of("type", "error", "message", message));
            emitter.send(SseEmitter.event().data(errJson));
        } catch (Exception e) {
            log.debug("SSE 错误提示发送失败: {}", e.getMessage());
        }
    }

    private final ObjectMapper jsonMapper = new ObjectMapper();

    /**
     * 从 SSE JSON delta 中提取 content 文本
     * 使用 Jackson 正确解析 JSON，避免简单字符串匹配在处理转义字符时的错误
     */
    private String extractContent(String json) {
        try {
            JsonNode root = jsonMapper.readTree(json);
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.isEmpty()) return null;
            JsonNode delta = choices.get(0).get("delta");
            if (delta == null) return null;
            JsonNode content = delta.get("content");
            if (content == null || content.isNull()) return null;
            String text = content.asText();
            return text.isEmpty() ? null : text;
        } catch (Exception e) {
            log.debug("解析 SSE 内容失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 把流中途的 {"error":{...}} 事件转成异常。
     * <p>DeepSeek 在限流、欠费等场景下会直接在 SSE 里推 error 对象，此时没有 choices，
     * {@link #extractContent} 会返回 null 把它静默丢弃——前端只看到“空回答”，熔断器还会记成成功。
     * 放在 .map() 里且位于熔断器之前：异常会走 error 回调，前端收到错误提示，熔断器记为失败。
     */
    private ServerSentEvent<String> failOnStreamError(ServerSentEvent<String> event) {
        String data = event.data();
        if (data == null) return event;
        try {
            JsonNode root = jsonMapper.readTree(data);
            JsonNode error = root == null ? null : root.get("error");
            if (error == null || error.isNull()) return event;
            JsonNode message = error.get("message");
            String detail = message != null && !message.isNull() && !message.asText().isBlank()
                    ? message.asText() : error.toString();
            throw new BusinessException("AI 返回错误：" + detail);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // 不是 JSON（如 [DONE]、注释行）或没有 error 字段：原样交给 extractContent 处理
            return event;
        }
    }
}