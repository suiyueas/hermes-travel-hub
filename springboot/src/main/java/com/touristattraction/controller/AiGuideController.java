package com.touristattraction.controller;

import com.touristattraction.entity.vo.SessionListVO;
import com.touristattraction.service.AiGuideService;
import com.touristattraction.service.SubscriptionService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.QuotaUtil;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI 智能导游控制器
 */
@RestController
@RequestMapping("/api/guide")
@RequiredArgsConstructor
public class AiGuideController {

    private final AiGuideService aiGuideService;
    private final SubscriptionService subscriptionService;

    /**
     * 获取历史会话列表
     */
    @GetMapping("/sessions")
    public Result<List<SessionListVO>> getSessions() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(aiGuideService.getSessions(userId));
    }

    /**
     * 获取会话消息列表
     */
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<?> getMessages(@PathVariable Long sessionId) {
        return Result.success(aiGuideService.getMessages(SecurityUtil.getCurrentUserId(), sessionId));
    }

    /**
     * 删除会话
     */
    @DeleteMapping("/sessions/{sessionId}")
    public Result<Void> deleteSession(@PathVariable Long sessionId) {
        aiGuideService.deleteSession(SecurityUtil.getCurrentUserId(), sessionId);
        return Result.success();
    }

    /**
     * AI 导游对话（SSE 流式响应）
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody Map<String, Object> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        // 订阅配额拦截：免费用户每天 10 次 AI 对话，超限直接返回 SSE error 事件
        if (userId != null && !subscriptionService.checkFeatureAccess(userId, "ai_chat")) {
            return QuotaUtil.quotaDeniedSse("AI 对话", 10);
        }
        if (userId != null) {
            subscriptionService.incrementUsage(userId, "ai", 1);
        }
        String message = (String) body.get("message");
        Long sessionId = body.get("sessionId") != null ? 
            Long.valueOf(body.get("sessionId").toString()) : null;
        return aiGuideService.chat(userId, message, sessionId);
    }
}
