package com.touristattraction.system.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.domain.Result;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

/**
 * 接口限流过滤器（Redis 固定窗口，1 分钟）。
 *
 * - 普通 /api/** 接口：按 IP 或登录用户限流，默认 60 次/分钟；
 * - 会产生真实付费调用的 AI 接口：10 次/分钟，且 Redis 异常时 fail-closed，
 *   避免 Redis 故障期间匿名请求无限刷 DeepSeek / Tavily 账单。
 *
 * 注意：本过滤器在 Spring Security 过滤器链之后执行，因此能读取到 JWT 过滤器
 * 写入的 userId 属性；匿名请求退化为按客户端 IP 限流。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    /** 会调用外部付费模型的接口（仅统计 POST，避免误伤会话列表等 GET） */
    private static final List<String> AI_PATHS = List.of(
            "/api/rag/ask",
            "/api/search/ai",
            "/api/recommend/chat",
            "/api/guide/chat",
            "/api/trips/generate",
            "/api/travelogue/generate"
    );

    /** 认证接口按 IP 严格限流，降低暴力破解风险 */
    private static final List<String> AUTH_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh",
            "/api/admin/auth/login",
            "/api/admin/auth/refresh"
    );

    private static final Duration WINDOW_TTL = Duration.ofSeconds(70);

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${rate-limit.default-limit:60}")
    private int defaultLimit;

    @Value("${rate-limit.ai-limit:10}")
    private int aiLimit;

    @Value("${rate-limit.auth-limit:10}")
    private int authLimit;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!enabled || !path.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean post = "POST".equalsIgnoreCase(request.getMethod());
        boolean ai = post && AI_PATHS.contains(path);
        boolean auth = post && AUTH_PATHS.contains(path);
        String category = ai ? "ai" : (auth ? "auth" : "api");
        int limit = ai ? aiLimit : (auth ? authLimit : defaultLimit);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        long window = System.currentTimeMillis() / 60_000L;
        // 认证接口只按 IP 计（此时还没有登录态）
        String identity = auth ? "ip:" + resolveIp(request) : resolveIdentity(request);
        String key = "rate-limit:" + category + ":" + identity + ":" + window;

        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, WINDOW_TTL);
            }
            if (count != null && count > limit) {
                reject(response, 429,
                        ai ? "请求过于频繁，AI 接口每分钟限 " + limit + " 次，请稍后再试"
                        : auth ? "登录/注册请求过于频繁，每分钟限 " + limit + " 次，请稍后再试"
                        : "请求过于频繁，请稍后再试");
                return;
            }
        } catch (Exception e) {
            if (ai) {
                // AI 接口 fail-closed：Redis 不可用时宁可拒绝，也不能敞开付费调用
                log.error("Redis unavailable while limiting AI endpoint {}, rejecting request", path, e);
                reject(response, 503, "服务繁忙，请稍后再试");
                return;
            }
            log.warn("Redis unavailable while limiting {}, allowing request", path, e);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 登录用户按用户 ID 限流（换 IP 也无法绕过），匿名请求按 IP 限流。
     * 只有 nginx 设置了 X-Real-IP / X-Forwarded-For，后端端口不再对公网开放。
     */
    private String resolveIdentity(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        if (userId != null) {
            return "u:" + userId;
        }
        return "ip:" + resolveIp(request);
    }

    private String resolveIp(HttpServletRequest request) {
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Retry-After", String.valueOf(60 - (System.currentTimeMillis() / 1000 % 60)));
        objectMapper.writeValue(response.getWriter(), Result.error(status, message));
    }
}
