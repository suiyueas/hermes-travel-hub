package com.touristattraction.controller;

import com.touristattraction.entity.UserMemory;
import com.touristattraction.entity.UserTravelProfile;
import com.touristattraction.service.MemoryService;
import com.touristattraction.system.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 记忆增强用户画像控制器
 * 提供用户记忆管理和画像查询接口
 */
@Tag(name = "用户画像", description = "记忆增强用户画像管理")
@RestController
@RequestMapping("/api/memory")
@RequiredArgsConstructor
public class MemoryController {

    private final MemoryService memoryService;

    @Operation(summary = "获取用户画像")
    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile() {
        Long userId = SecurityUtil.getCurrentUserId();
        UserTravelProfile profile = memoryService.getOrCreateProfile(userId);
        List<UserMemory> memories = memoryService.getTopMemories(userId, 20);

        Map<String, Object> result = new HashMap<>();
        result.put("profile", profile);
        result.put("memories", memories);
        result.put("recommendContext", memoryService.generateRecommendationContext(userId));
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "获取用户记忆列表")
    @GetMapping("/memories")
    public ResponseEntity<List<UserMemory>> getMemories(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String memoryType,
            @RequestParam(defaultValue = "20") int limit) {
        Long userId = SecurityUtil.getCurrentUserId();
        List<UserMemory> memories;
        if (category != null) {
            memories = memoryService.getUserMemoriesByCategory(userId, category);
        } else if (memoryType != null) {
            memories = memoryService.getUserMemoriesByType(userId, memoryType);
        } else {
            memories = memoryService.getTopMemories(userId, limit);
        }
        return ResponseEntity.ok(memories);
    }

    @Operation(summary = "手动添加偏好记忆")
    @PostMapping("/memories")
    public ResponseEntity<Map<String, Object>> addMemory(@RequestBody AddMemoryRequest request) {
        Long userId = SecurityUtil.getCurrentUserId();
        memoryService.recordMemory(userId, "preference", request.getCategory(),
                request.getEntityId(), request.getEntityName(),
                request.getMemoryKey(), request.getMemoryValue(), "explicit");

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "记忆已保存");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "删除记忆")
    @DeleteMapping("/memories/{id}")
    public ResponseEntity<Map<String, Object>> deleteMemory(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "请先登录"));
        }
        // 归属校验在 service 层完成：他人记忆返回 403，不存在的记忆返回 404
        memoryService.deleteMemory(userId, id);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "记忆已删除");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "获取推荐上下文")
    @GetMapping("/context")
    public ResponseEntity<Map<String, Object>> getRecommendContext() {
        Long userId = SecurityUtil.getCurrentUserId();
        String context = memoryService.generateRecommendationContext(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("context", context);
        return ResponseEntity.ok(result);
    }

    @Data
    public static class AddMemoryRequest {
        private String category;
        private Long entityId;
        private String entityName;
        private String memoryKey;
        private String memoryValue;
    }
}
