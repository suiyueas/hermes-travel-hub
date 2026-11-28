package com.touristattraction.system.controller;

import com.touristattraction.system.domain.AdminLoginUser;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.domain.dto.AdminLoginDTO;
import com.touristattraction.system.domain.vo.AdminLoginVO;
import com.touristattraction.system.mapper.AdminUserMapper;
import com.touristattraction.system.service.impl.AdminUserDetailsServiceImpl;
import com.touristattraction.system.utils.AdminJwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 管理端认证控制器（独立于用户端 AuthController）
 */
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminJwtUtil adminJwtUtil;
    private final AdminUserMapper adminUserMapper;
    private final AdminUserDetailsServiceImpl adminUserDetailsService;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public Result<AdminLoginVO> login(@Valid @RequestBody AdminLoginDTO dto, HttpServletRequest request) {
        try {
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword());
            // 本地构造管理端认证器，不注册为 Spring Bean，
            // 避免它被全局 AuthenticationManager 用作用户端登录的认证器
            DaoAuthenticationProvider provider = new DaoAuthenticationProvider(adminUserDetailsService);
            provider.setPasswordEncoder(passwordEncoder);
            Authentication authentication = provider.authenticate(authToken);

            AdminLoginUser loginUser = (AdminLoginUser) authentication.getPrincipal();
            String ip = getClientIp(request);
            adminUserMapper.updateLastLogin(loginUser.getId(), LocalDateTime.now(), ip);

            String accessToken = adminJwtUtil.generateToken(loginUser.getId(), loginUser.getUsername());
            String refreshToken = adminJwtUtil.generateRefreshToken(loginUser.getId(), loginUser.getUsername());

            AdminLoginVO vo = new AdminLoginVO();
            vo.setAdminId(loginUser.getId());
            vo.setUsername(loginUser.getUsername());
            vo.setDisplayName(loginUser.getDisplayName());
            vo.setAvatar(loginUser.getAvatar());
            vo.setAccessToken(accessToken);
            vo.setRefreshToken(refreshToken);

            return Result.success(vo);
        } catch (BadCredentialsException e) {
            throw new com.touristattraction.system.exception.BusinessException(401, "用户名或密码错误");
        } catch (DisabledException e) {
            throw new com.touristattraction.system.exception.BusinessException(403, "账号已被禁用");
        }
    }

    @PostMapping("/refresh")
    public Result<AdminLoginVO> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (refreshToken == null || !adminJwtUtil.validateToken(refreshToken)) {
            throw new com.touristattraction.system.exception.BusinessException(401, "Refresh Token 无效");
        }
        if (!"refresh".equals(adminJwtUtil.getTokenType(refreshToken))) {
            throw new com.touristattraction.system.exception.BusinessException(401, "Token 类型错误");
        }

        Long adminId = adminJwtUtil.getAdminId(refreshToken);
        String username = adminJwtUtil.getUsername(refreshToken);

        String newAccessToken = adminJwtUtil.generateToken(adminId, username);
        String newRefreshToken = adminJwtUtil.generateRefreshToken(adminId, username);

        AdminLoginVO vo = new AdminLoginVO();
        vo.setAdminId(adminId);
        vo.setUsername(username);
        vo.setAccessToken(newAccessToken);
        vo.setRefreshToken(newRefreshToken);

        return Result.success(vo);
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}