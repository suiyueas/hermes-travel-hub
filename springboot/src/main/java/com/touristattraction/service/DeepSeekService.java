package com.touristattraction.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * DeepSeek AI 服务接口
 */
public interface DeepSeekService {

    /**
     * 非思考模式调用（对话推荐、天气穿搭）
     */
    String chat(String prompt);

    /**
     * 思考模式调用（行程生成、游记创作、预算优化）
     */
    String reasoning(String prompt);

    /**
     * SSE 流式调用（对话式推荐）
     */
    void streamChat(String prompt, SseEmitter emitter);

    /**
     * SSE 流式调用 — 支持多轮对话消息列表（system + history + user）
     * @param messages    消息列表（含 system / user / assistant 角色）
     * @param emitter     SSE 发射器
     * @param onContent   每个文本片段的回调（用于累积完整回复）
     * @param onComplete  流完成后回调，传入完整响应内容
     */
    void streamChat(List<Map<String, String>> messages, SseEmitter emitter,
                    Consumer<String> onContent, Consumer<String> onComplete);

    /**
     * SSE 流式思考调用（行程微调、游记生成）
     */
    void streamReasoning(String prompt, SseEmitter emitter);

    /**
     * SSE 流式调用 + 内容收集（用于行程微调等需解析完整响应的场景）
     * @param prompt     用户提示词
     * @param emitter    SSE 发射器
     * @param onChunk    每个 token 回调（推送前端，可实时显示思考内容）
     * @param onComplete 流完成后回调，传入完整响应内容
     */
    void streamReasoningWithCollect(String prompt, SseEmitter emitter,
                                    Consumer<String> onChunk, Consumer<String> onComplete);

    /**
     * 获取Token使用统计
     * @return 包含 promptTokens, completionTokens, totalTokens 的Map
     */
    Map<String, Integer> getTokenUsage();
}
