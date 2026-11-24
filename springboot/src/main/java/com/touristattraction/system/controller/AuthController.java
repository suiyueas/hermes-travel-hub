package com.touristattraction.system.controller;

import com.touristattraction.system.domain.LoginUser;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.domain.dto.LoginDTO;
import com.touristattraction.system.domain.dto.RegisterDTO;
import com.touristattraction.system.domain.vo.LoginVO;
import com.touristattraction.system.domain.vo.UserVO;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.service.UserService;
import com.touristattraction.system.utils.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));

        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String accessToken = jwtUtil.generateToken(loginUser.getUserId(), loginUser.getUsername(), loginUser.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(loginUser.getUserId(), loginUser.getUsername(), loginUser.getRole());

        LoginVO vo = new LoginVO();
        vo.setUserId(loginUser.getUserId());
        vo.setUsername(loginUser.getUsername());
        vo.setRole(loginUser.getRole());
        vo.setAccessToken(accessToken);
        vo.setRefreshToken(refreshToken);

        return Result.success(vo);
    }

    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        UserVO userVO = userService.register(dto);
        return Result.success(userVO);
    }

    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (refreshToken == null || !jwtUtil.validateToken(refreshToken)) {
            throw new BusinessException(401, "Refresh Token 无效");
        }
        if (!"refresh".equals(jwtUtil.getTokenType(refreshToken))) {
            throw new BusinessException(401, "Token 类型错误");
        }

        Long userId = jwtUtil.getUserId(refreshToken);
        String username = jwtUtil.getUsername(refreshToken);
        String role = jwtUtil.getRole(refreshToken);

        String newAccessToken = jwtUtil.generateToken(userId, username, role);
        String newRefreshToken = jwtUtil.generateRefreshToken(userId, username, role);

        LoginVO vo = new LoginVO();
        vo.setUserId(userId);
        vo.setUsername(username);
        vo.setRole(role);
        vo.setAccessToken(newAccessToken);
        vo.setRefreshToken(newRefreshToken);

        return Result.success(vo);
    }
}
