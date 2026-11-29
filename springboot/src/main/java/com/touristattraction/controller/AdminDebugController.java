package com.touristattraction.controller;

import com.touristattraction.entity.UserMemory;
import com.touristattraction.entity.UserTravelProfile;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.service.MemoryService;
import com.touristattraction.service.RecommendService;
import com.touristattraction.service.SpotService;
import com.touristattraction.service.UserLifecycleService;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理员调试工具控制器
 * 提供模拟用户视角、查看推荐流等调试功能
 */
@Tag(name = "管理员调试", description = "模拟用户视角调试工具")
@RestController
@RequestMapping("/api/admin/debug")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminDebugController {

    private final UserMapper userMapper;
    private final MemoryService memoryService;
    private final RecommendService recommendService;
    private final UserLifecycleService userLifecycleService;


    @Operation(summary = "获取用户完整画像（调试）")
    @GetMapping("/user/{userId}/profile")
    public ResponseEntity<Map<String, Object>> getUserProfile(@PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();

        // 1. 基础用户信息
        User user = userMapper.findById(userId);
        if (user == null) {
            result.put("error", "用户不存在");
            return ResponseEntity.ok(result);
        }
        result.put("user", user);

        // 2. 旅行画像
        UserTravelProfile profile = memoryService.getOrCreateProfile(userId);
        result.put("travelProfile", profile);

        // 3. 记忆列表
        List<UserMemory> memories = memoryService.getUserMemories(userId);
        result.put("memories", memories);
        result.put("memoryCount", memories.size());

        // 4. 按类型分组的记忆
        Map<String, List<UserMemory>> memoriesByType = memories.stream()
                .collect(Collectors.groupingBy(UserMemory::getMemoryType));
        result.put("memoriesByType", memoriesByType);

        // 5. 按分类分组的记忆
        Map<String, List<UserMemory>> memoriesByCategory = memories.stream()
                .collect(Collectors.groupingBy(UserMemory::getCategory));
        result.put("memoriesByCategory", memoriesByCategory);

        return ResponseEntity.ok(result);
    }

    @Operation(summary = "模拟用户推荐结果")
    @GetMapping("/user/{userId}/recommendations")
    public ResponseEntity<Map<String, Object>> simulateUserRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        Map<String, Object> result = new HashMap<>();

        // 1. 获取用户信息
        User user = userMapper.findById(userId);
        result.put("user", user);

        // 2. 模拟推荐
        List<SpotVO> recommendations = recommendService.profileRecommend(userId, limit);
        result.put("recommendations", recommendations);
        result.put("recommendationCount", recommendations.size());

        // 3. 获取推荐理由
        Map<Long, List<String>> reasonsMap = new HashMap<>();
        for (SpotVO spot : recommendations) {
            List<String> reasons = recommendService.getRecommendReasons(userId, spot.getId());
            reasonsMap.put(spot.getId(), reasons);
        }
        result.put("recommendReasons", reasonsMap);

        // 4. 推荐上下文
        String context = memoryService.generateRecommendationContext(userId);
        result.put("recommendContext", context);

        return ResponseEntity.ok(result);
    }

    @Operation(summary = "查看用户记忆详情")
    @GetMapping("/user/{userId}/memories")
    public ResponseEntity<Map<String, Object>> getUserMemories(
            @PathVariable Long userId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String memoryType) {
        Map<String, Object> result = new HashMap<>();

        List<UserMemory> memories;
        if (category != null) {
            memories = memoryService.getUserMemoriesByCategory(userId, category);
            result.put("category", category);
        } else if (memoryType != null) {
            memories = memoryService.getUserMemoriesByType(userId, memoryType);
            result.put("memoryType", memoryType);
        } else {
            memories = memoryService.getUserMemories(userId);
        }

        result.put("memories", memories);
        result.put("count", memories.size());

        // 统计信息
        Map<String, Long> stats = memories.stream()
                .collect(Collectors.groupingBy(UserMemory::getMemoryType, Collectors.counting()));
        result.put("stats", stats);

        return ResponseEntity.ok(result);
    }

    @Operation(summary = "模拟AI对话上下文")
    @GetMapping("/user/{userId}/ai-context")
    public ResponseEntity<Map<String, Object>> simulateAiContext(@PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();

        // 1. 用户画像上下文
        User user = userMapper.findById(userId);
        result.put("user", user);

        // 2. 记忆上下文
        String memoryContext = memoryService.generateRecommendationContext(userId);
        result.put("memoryContext", memoryContext);

        // 3. 解析后的上下文
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> contextMap = mapper.readValue(memoryContext, new com.fasterxml.jackson.core.type.TypeReference<>() {});
            result.put("parsedContext", contextMap);
        } catch (Exception e) {
            result.put("parseError", e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

    @Operation(summary = "测试推荐算法")
    @PostMapping("/test-recommend")
    public ResponseEntity<Map<String, Object>> testRecommendation(@RequestBody TestRecommendRequest request) {
        Map<String, Object> result = new HashMap<>();

        // 模拟推荐
        SpotQueryDTO query = new SpotQueryDTO();
        if (request.getCity() != null) query.setCity(request.getCity());
        if (request.getCategory() != null) query.setCategory(request.getCategory());

        List<SpotVO> recommendations = recommendService.structuredRecommend(query);
        result.put("recommendations", recommendations.stream().limit(request.getLimit()).collect(Collectors.toList()));
        result.put("totalCount", recommendations.size());

        return ResponseEntity.ok(result);
    }

    @Operation(summary = "用户分群统计")
    @GetMapping("/user-segments")
    public ResponseEntity<Map<String, Object>> getUserSegments() {
        Map<String, Object> stats = userLifecycleService.getSegmentStatistics();

        long total = toLong(stats.get("totalUsers"));
        long newUsers = toLong(stats.get("newUsers"));
        long activeUsers = toLong(stats.get("activeUsers"));
        long highValue = toLong(stats.get("highValueUsers"));
        long dormant = Math.max(0, total - activeUsers);

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", total);
        result.put("newUsers", Map.of("count", newUsers, "description", "注册7天内"));
        result.put("activeUsers", Map.of("count", activeUsers, "description", "30天内有行程"));
        result.put("dormantUsers", Map.of("count", dormant, "description", "30天以上无行程"));
        result.put("highValueUsers", Map.of("count", highValue, "description", "出行次数>5"));
        result.put("segmentCounts", stats.getOrDefault("segmentCounts", List.of()));
        return ResponseEntity.ok(result);
    }

    private long toLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    @Data
    public static class TestRecommendRequest {
        private String city;
        private String category;
        private int limit = 10;
    }
}
