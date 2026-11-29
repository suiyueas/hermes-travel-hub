package com.touristattraction.system.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 站内通知实时推送通道：/ws/notifications?token=<accessToken>
 *
 * 使用原生 WebSocket + JSON 消息，前端无需 STOMP 依赖。
 * 握手时校验用户 JWT，按 userId 建立会话注册表；推送失败自动清理失效会话。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = resolveUserId(session);
        if (userId == null) {
            try {
                session.close(CloseStatus.POLICY_VIOLATION.withReason("invalid token"));
            } catch (IOException ignored) {
            }
            return;
        }
        sessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(session);
        session.getAttributes().put("userId", userId);
        log.debug("通知 WebSocket 已连接: userId={}", userId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // 客户端仅接收推送；忽略上行内容，避免被用于消息放大
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        remove(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.debug("通知 WebSocket 传输异常", exception);
        remove(session);
    }

    /** 向指定用户推送一条通知（JSON 序列化后的 Notification） */
    public void push(Long userId, Object notification) {
        if (userId == null) return;
        Set<WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null || userSessions.isEmpty()) return;
        String payload;
        try {
            Map<String, Object> message = Map.of("type", "notification", "data", notification);
            payload = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.warn("通知消息序列化失败", e);
            return;
        }
        for (WebSocketSession session : userSessions) {
            try {
                if (session.isOpen()) {
                    synchronized (session) {
                        session.sendMessage(new TextMessage(payload));
                    }
                }
            } catch (Exception e) {
                log.debug("通知推送失败，关闭会话", e);
                remove(session);
            }
        }
    }

    private Long resolveUserId(WebSocketSession session) {
        String token = tokenFromUri(session.getUri());
        if (token == null) {
            String auth = session.getHandshakeHeaders().getFirst("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                token = auth.substring(7);
            }
        }
        if (token == null || !jwtUtil.validateToken(token) || !"access".equals(jwtUtil.getTokenType(token))) {
            return null;
        }
        return jwtUtil.getUserId(token);
    }

    private String tokenFromUri(URI uri) {
        if (uri == null || uri.getQuery() == null) return null;
        for (String param : uri.getQuery().split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && "token".equals(kv[0])) return kv[1];
        }
        return null;
    }

    private void remove(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        if (userId instanceof Long id) {
            Set<WebSocketSession> userSessions = sessions.get(id);
            if (userSessions != null) {
                userSessions.remove(session);
                if (userSessions.isEmpty()) sessions.remove(id);
            }
        }
    }
}
