package com.touristattraction.system.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.filter.AdminJwtAuthenticationFilter;
import com.touristattraction.system.filter.JwtAuthenticationFilter;
import com.touristattraction.system.service.impl.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security 配置
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AdminJwtAuthenticationFilter adminJwtAuthenticationFilter;
    private final ObjectMapper objectMapper;
    private final UserDetailsServiceImpl userDetailsService;

    /** 允许跨域的前端来源，逗号分隔；生产环境通过 CORS_ALLOWED_ORIGINS 覆盖 */
    // 默认包含用户端 5173 与管理端 5174 两个 dev 端口（含 127.0.0.1 写法），
    // 生产通过 CORS_ALLOWED_ORIGINS 覆盖
    @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173,http://127.0.0.1:5174,http://localhost:8080,http://localhost}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .headers(h -> h
                        .contentSecurityPolicy(csp -> csp.policyDirectives("frame-ancestors 'self'"))
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::disable)
                )
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 公开接口
                        .requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/refresh").permitAll()
                        // 管理端公开接口（独立登录）
                        .requestMatchers("/api/admin/auth/login", "/api/admin/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/spots", "/api/spots/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/foods", "/api/foods/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/cultures", "/api/cultures/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/travelogues", "/api/travelogues/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reviews", "/api/reviews/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/stats/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/favorite-folders/share/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/travelogue/published", "/api/travelogue/published/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/trips/published", "/api/trips/published/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/travelogue/my").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/travelogue/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/search", "/api/search/**").permitAll()
                        // AI人格列表与当前人格只读接口：游客可浏览/临时切换（保存仍需登录）
                        .requestMatchers(HttpMethod.GET, "/api/ai-persona/list", "/api/ai-persona/my").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/rag/search", "/api/rag/search/**", "/api/rag/hot/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/rag/ask").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/search/ai").permitAll()
                        .requestMatchers("/api/recommend/chat").permitAll()
                        // 旅行榜单是公开的真实数据榜单，游客无需登录即可查看
                        .requestMatchers(HttpMethod.GET, "/api/recommend/leaderboard").permitAll()
                        .requestMatchers("/files/**").permitAll()
                        .requestMatchers("/foods/**").permitAll()
                        .requestMatchers("/spots/**").permitAll()
                        .requestMatchers("/images/**").permitAll()
                        .requestMatchers("/cultures/**").permitAll()
                        .requestMatchers("/api/upload/**").authenticated()
                        // 监控与 API 文档不再公开：仅健康检查对外，其余需管理员 JWT
                        // 后端端口只绑定 127.0.0.1，Prometheus 可从本机抓取；nginx 不代理 /actuator
                        .requestMatchers("/actuator/health", "/actuator/info", "/actuator/prometheus").permitAll()
                        .requestMatchers("/actuator/**", "/doc.html", "/swagger-ui/**", "/v3/api-docs/**", "/webjars/**")
                            .hasAuthority("ROLE_ADMIN")
                        // WebSocket 握手放行，鉴权在 handler 中按 token 校验 userId
                        .requestMatchers("/ws/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 管理接口需 ADMIN 角色（AdminJwtAuthenticationFilter 会设置 ROLE_ADMIN 权限）
                        .requestMatchers("/api/admin/**").hasAuthority("ROLE_ADMIN")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            response.setStatus(401);
                            response.getWriter().write(objectMapper.writeValueAsString(
                                    Result.error(401, "未登录或 Token 已过期")));
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            response.setStatus(403);
                            response.getWriter().write(objectMapper.writeValueAsString(
                                    Result.error(403, "没有访问权限")));
                        })
                )
                // 管理端过滤器在前，用户端过滤器在后（管理端路径在 JwtAuthenticationFilter 中已跳过）
                .addFilterBefore(adminJwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * 用户端认证提供器：注册为 Bean 供全局 AuthenticationManager 使用。
     * 管理端的 DaoAuthenticationProvider 不注册为 Bean（见 AdminAuthController），
     * 否则会劫持全局认证，导致用户端登录错误地查询 admin_users 表。
     */
    @Bean
    public DaoAuthenticationProvider userAuthenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = java.util.Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}