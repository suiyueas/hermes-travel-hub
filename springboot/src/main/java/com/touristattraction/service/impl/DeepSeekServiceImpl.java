package com.touristattraction.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.system.config.DeepSeekConfig;
import com.touristattraction.system.exception.BusinessException;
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

    @Value("${ai.cache.enabled:true}")
    private boolean cacheEnabled;

    @Value("${ai.cache.ttl-minutes:5}")
    private long cacheTtlMinutes;

    @Value("${ai.cache.max-chars:6000}")
    private int cacheMaxChars;

    // Token使用统计
    private final AtomicInteger totalPromptTokens = new AtomicInteger(0);
    private final AtomicInteger totalCompletionTokens = new AtomicInteger(0);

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
        if (cached != null) return cached;
        String answer = callModel(model, prompt, false);
        putCached(key, answer, prompt);
        return answer;
    }

    @Override
    public String reasoning(String prompt) {
        String model = deepSeekConfig.getReasoningModel();
        String key = cacheKey(model, prompt);
        String cached = getCached(key);
        if (cached != null) return cached;
        String answer = callModel(model, prompt, true);
        putCached(key, answer, prompt);
        return answer;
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
                    .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {});

            flux.subscribe(
                    event -> {
                        try {
                            String data = event.data();
                            if (data == null) return;
                            if ("[DONE]".equals(data.trim())) {
                                // 流结束，触发完成回调
                                if (onComplete != null) {
                                    onComplete.accept(fullContent.toString());
                                } else {
                                    emitter.complete();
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
                        try { emitter.complete(); } catch (Exception ignored) {}
                    },
                    () -> {
                        // flux 自然完成时的兜底（onComplete 回调已处理正常完成，此处仅处理异常/空流情况）
                        try { emitter.complete(); } catch (Exception ignored) {}
                    }
            );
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
                    .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {});

            flux.subscribe(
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
                        try { emitter.complete(); } catch (Exception ignored) {}
                    },
                    () -> {
                        putCached(cacheKey, fullContent.toString(), requestText);
                        try { emitter.complete(); } catch (Exception ignored) {}
                    }
            );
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
                    .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {});

            flux.subscribe(
                    event -> {
                        try {
                            String data = event.data();
                            if (data == null) return;
                            if ("[DONE]".equals(data.trim())) {
                                // 流结束，触发完成回调
                                onComplete.accept(fullContent.toString());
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
                        try {
                            String errJson = "{\"type\":\"error\",\"message\":\"" + error.getMessage() + "\"}";
                            emitter.send(SseEmitter.event().data(errJson));
                        } catch (Exception ignored) {}
                        try { emitter.complete(); } catch (Exception ignored) {}
                    },
                    () -> {
                        // 确保 emitter 被关闭（如果上面 onComplete 没关则这里关）
                        try { emitter.complete(); } catch (Exception ignored) {}
                    }
            );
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
}
