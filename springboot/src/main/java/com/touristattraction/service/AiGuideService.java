package com.touristattraction.service;

import com.touristattraction.entity.vo.SessionListVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI 智能导游服务接口
 */
public interface AiGuideService {

    /**
     * 获取用户的导游会话列表
     */
    List<SessionListVO> getSessions(Long userId);

    /**
     * 获取会话消息列表
     */
    List<Map<String, Object>> getMessages(Long userId, Long sessionId);

    /**
     * 删除会话
     */
    void deleteSession(Long userId, Long sessionId);

    /**
     * AI 导游对话（流式响应）
     */
    SseEmitter chat(Long userId, String message, Long sessionId);
}
