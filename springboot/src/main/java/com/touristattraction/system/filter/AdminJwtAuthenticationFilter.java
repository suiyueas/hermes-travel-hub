package com.touristattraction.system.filter;

import com.touristattraction.system.domain.AdminLoginUser;
import com.touristattraction.system.utils.AdminJwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 管理员 JWT 认证过滤器（独立于用户端 JwtAuthenticationFilter）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminJwtAuthenticationFilter extends OncePerRequestFilter {

    private final AdminJwtUtil adminJwtUtil;

    /**
     * 仅管理端路径（以及需要 ROLE_ADMIN 的监控/文档路径）才用 admin 密钥校验。
     * 用户端请求携带的是用户 JWT，若也走这里校验，会因签名密钥不同
     * 产生大量 "JWT signature does not match" 的 WARN 噪音。
     * 与 JwtAuthenticationFilter 跳过 /api/admin/** 的处理对称。
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(path.startsWith("/api/admin/")
                || path.startsWith("/actuator/")
                || path.equals("/doc.html")
                || path.startsWith("/swagger-ui/")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/webjars/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);

        if (StringUtils.hasText(token) && adminJwtUtil.validateToken(token)) {
            String tokenType = adminJwtUtil.getTokenType(token);
            if ("access".equals(tokenType)) {
                Long adminId = adminJwtUtil.getAdminId(token);
                String username = adminJwtUtil.getUsername(token);

                AdminLoginUser loginUser = new AdminLoginUser();
                loginUser.setId(adminId);
                loginUser.setUsername(username);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                loginUser, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
                SecurityContextHolder.getContext().setAuthentication(authentication);

                request.setAttribute("adminId", adminId);
            }
        }

        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}