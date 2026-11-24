package com.touristattraction.controller;

import com.touristattraction.entity.SubscriptionPlan;
import com.touristattraction.entity.UserSubscription;
import com.touristattraction.service.SubscriptionService;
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
 * 订阅控制器 - C端增值服务
 */
@Tag(name = "订阅服务", description = "C端增值服务订阅管理")
@RestController
@RequestMapping("/api/subscription")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @Operation(summary = "获取所有套餐")
    @GetMapping("/plans")
    public ResponseEntity<List<SubscriptionPlan>> getPlans() {
        return ResponseEntity.ok(subscriptionService.getAvailablePlans());
    }

    @Operation(summary = "获取套餐详情")
    @GetMapping("/plans/{planCode}")
    public ResponseEntity<SubscriptionPlan> getPlan(@PathVariable String planCode) {
        return ResponseEntity.ok(subscriptionService.getPlan(planCode));
    }

    @Operation(summary = "获取我的订阅")
    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> getMySubscription() {
        Long userId = SecurityUtil.getCurrentUserId();
        UserSubscription subscription = subscriptionService.getUserSubscription(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("subscription", subscription);
        if (subscription != null) {
            result.put("plan", subscriptionService.getPlan(subscription.getPlanCode()));
        }
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "检查功能访问权限")
    @GetMapping("/check/{feature}")
    public ResponseEntity<Map<String, Object>> checkFeatureAccess(@PathVariable String feature) {
        Long userId = SecurityUtil.getCurrentUserId();
        boolean hasAccess = subscriptionService.checkFeatureAccess(userId, feature);

        Map<String, Object> result = new HashMap<>();
        result.put("feature", feature);
        result.put("hasAccess", hasAccess);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "创建订阅")
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createSubscription(@RequestBody CreateSubscriptionRequest request) {
        Long userId = SecurityUtil.getCurrentUserId();
        UserSubscription subscription = subscriptionService.createSubscription(
                userId, request.getPlanCode(), request.getPaymentMethod());

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("subscription", subscription);
        result.put("message", "订阅创建成功");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "取消订阅")
    @PostMapping("/cancel")
    public ResponseEntity<Map<String, Object>> cancelSubscription() {
        Long userId = SecurityUtil.getCurrentUserId();
        subscriptionService.cancelSubscription(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "订阅已取消");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "获取订阅历史")
    @GetMapping("/history")
    public ResponseEntity<List<UserSubscription>> getSubscriptionHistory() {
        Long userId = SecurityUtil.getCurrentUserId();
        return ResponseEntity.ok(subscriptionService.getSubscriptionHistory(userId));
    }

    @Data
    public static class CreateSubscriptionRequest {
        private String planCode;
        private String paymentMethod;
    }
}
