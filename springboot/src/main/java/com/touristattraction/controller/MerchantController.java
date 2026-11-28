package com.touristattraction.controller;

import com.touristattraction.entity.Merchant;
import com.touristattraction.service.MerchantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商户控制器 - B端赋能
 */
@Tag(name = "商户管理", description = "B端商户入驻和管理")
@RestController
@RequestMapping("/api/merchant")
@RequiredArgsConstructor
public class MerchantController {

    private final MerchantService merchantService;

    @Operation(summary = "获取所有商户")
    @GetMapping("/list")
    public ResponseEntity<List<Merchant>> getAllMerchants() {
        return ResponseEntity.ok(merchantService.getAllMerchants());
    }

    @Operation(summary = "获取商户详情")
    @GetMapping("/{id}")
    public ResponseEntity<Merchant> getMerchant(@PathVariable Long id) {
        return ResponseEntity.ok(merchantService.getMerchant(id));
    }

    @Operation(summary = "根据类型获取商户")
    @GetMapping("/type/{type}")
    public ResponseEntity<List<Merchant>> getMerchantsByType(@PathVariable String type) {
        return ResponseEntity.ok(merchantService.getMerchantsByType(type));
    }

    @Operation(summary = "根据城市获取商户")
    @GetMapping("/city/{city}")
    public ResponseEntity<List<Merchant>> getMerchantsByCity(@PathVariable String city) {
        return ResponseEntity.ok(merchantService.getMerchantsByCity(city));
    }

    @Operation(summary = "创建商户")
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createMerchant(@RequestBody Merchant merchant) {
        Merchant created = merchantService.createMerchant(merchant);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("merchant", created);
        result.put("message", "商户创建成功，等待审核");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "更新商户")
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateMerchant(@PathVariable Long id, @RequestBody Merchant merchant) {
        Merchant updated = merchantService.updateMerchant(id, merchant);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("merchant", updated);
        result.put("message", "商户更新成功");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "审核商户")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/audit")
    public ResponseEntity<Map<String, Object>> auditMerchant(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String remark) {
        merchantService.auditMerchant(id, status, remark);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "审核完成");
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "获取商户统计")
    @GetMapping("/{id}/statistics")
    public ResponseEntity<Map<String, Object>> getMerchantStatistics(@PathVariable Long id) {
        return ResponseEntity.ok(merchantService.getMerchantStatistics(id));
    }

    @Operation(summary = "获取平台商户统计")
    @GetMapping("/platform/statistics")
    public ResponseEntity<Map<String, Object>> getPlatformStatistics() {
        return ResponseEntity.ok(merchantService.getPlatformStatistics());
    }
}
