package com.touristattraction.controller;

import com.touristattraction.entity.UserSegment;
import com.touristattraction.entity.UserLifecycleEvent;
import com.touristattraction.service.UserLifecycleService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户分群与生命周期管理控制器
 */
@Tag(name = "用户生命周期", description = "用户分群与生命周期管理")
@RestController
@RequestMapping("/api/lifecycle")
@RequiredArgsConstructor
public class UserLifecycleController {

    private final UserLifecycleService userLifecycleService;

    @Operation(summary = "获取所有用户分群")
    @GetMapping("/segments")
    public ResponseEntity<List<UserSegment>> getActiveSegments() {
        return ResponseEntity.ok(userLifecycleService.getActiveSegments());
    }

    @Operation(summary = "获取当前用户所属分群")
    @GetMapping("/my-segments")
    public ResponseEntity<Map<String, Object>> getMySegments() {
        Long userId = SecurityUtil.getCurrentUserId();
        List<UserSegment> segments = userLifecycleService.getUserSegments(userId);
        List<String> segmentCodes = userLifecycleService.calculateUserSegments(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("segments", segments);
        result.put("segmentCodes", segmentCodes);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "记录用户事件")
    @PostMapping("/events")
    public ResponseEntity<Map<String, Object>> recordEvent(@RequestBody Map<String, Object> request) {
        Long userId = SecurityUtil.getCurrentUserId();
        String eventType = (String) request.get("eventType");
        @SuppressWarnings("unchecked")
        Map<String, Object> eventData = (Map<String, Object>) request.get("eventData");

        userLifecycleService.recordEvent(userId, eventType, eventData);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "事件已记录");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "获取用户生命周期事件")
    @GetMapping("/events")
    public ResponseEntity<List<UserLifecycleEvent>> getMyEvents(
            @RequestParam(defaultValue = "20") int limit) {
        Long userId = SecurityUtil.getCurrentUserId();
        return ResponseEntity.ok(userLifecycleService.getUserEvents(userId, limit));
    }

    @Operation(summary = "查询今日签到状态")
    @GetMapping("/checkin/status")
    public Result<Map<String, Object>> getCheckinStatus() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(userLifecycleService.getCheckinStatus(userId));
    }

    @Operation(summary = "每日签到（发放连签积分）")
    @PostMapping("/checkin")
    public Result<Map<String, Object>> checkin() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(userLifecycleService.checkin(userId));
    }

    @Operation(summary = "获取分群统计")
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        return ResponseEntity.ok(userLifecycleService.getSegmentStatistics());
    }

    @Operation(summary = "检测流失风险用户")
    @GetMapping("/churn-risk")
    public ResponseEntity<Map<String, Object>> detectChurnRisk(
            @RequestParam(defaultValue = "30") int daysSinceLastLogin) {
        List<Long> userIds = userLifecycleService.detectChurnRiskUsers(daysSinceLastLogin);

        Map<String, Object> result = new HashMap<>();
        result.put("userIds", userIds);
        result.put("count", userIds.size());
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "检测可激活用户")
    @GetMapping("/reactivatable")
    public ResponseEntity<Map<String, Object>> detectReactivatable() {
        List<Long> userIds = userLifecycleService.detectReactivatableUsers();

        Map<String, Object> result = new HashMap<>();
        result.put("userIds", userIds);
        result.put("count", userIds.size());
        return ResponseEntity.ok(result);
    }
}
