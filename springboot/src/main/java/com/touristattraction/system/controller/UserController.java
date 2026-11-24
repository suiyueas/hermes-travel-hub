package com.touristattraction.system.controller;

import com.touristattraction.system.domain.Result;
import com.touristattraction.system.domain.dto.UpdateProfileDTO;
import com.touristattraction.system.domain.vo.UserVO;
import com.touristattraction.system.service.UserService;
import com.touristattraction.system.utils.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public Result<UserVO> getProfile() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(userService.getUserById(userId));
    }

    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(userService.updateProfile(userId, dto));
    }

    @PutMapping("/upgrade")
    public Result<Void> upgradeMember() {
        Long userId = SecurityUtil.getCurrentUserId();
        userService.upgradeMemberLevel(userId);
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        userService.changePassword(userId, body.get("oldPassword"), body.get("newPassword"));
        return Result.success();
    }
}
