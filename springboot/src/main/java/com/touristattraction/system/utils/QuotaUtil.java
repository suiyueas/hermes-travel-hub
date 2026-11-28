package com.touristattraction.system.utils;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 配额拦截时的 SSE 响应工具。
 *
 * SSE 接口不能直接返回 Result，因此通过一个立即完成、携带 error 事件的
 * SseEmitter 把「配额已用完」的提示送达前端（前端 sse.js / 各聊天页均处理 error 字段）。
 */
public final class QuotaUtil {

    private QuotaUtil() {}

    public static SseEmitter quotaDeniedSse(String featureName, int limit) {
        String message = "今日" + featureName + "次数已用完（免费版每天 " + limit
                + " 次），升级会员后可继续使用。";
        SseEmitter emitter = new SseEmitter(0L);
        try {
            // 同时提供 error/message 两种字段，兼容各前端页面的解析方式
            String payload = "{\"type\":\"error\",\"error\":\"" + message
                    + "\",\"message\":\"" + message + "\"}";
            emitter.send(SseEmitter.event().data(payload));
            emitter.complete();
        } catch (Exception ignored) {
            // 客户端已断开
        }
        return emitter;
    }
}
