package com.touristattraction.controller;

import com.touristattraction.entity.Trip;
import com.touristattraction.entity.dto.TripAdjustDTO;
import com.touristattraction.entity.dto.TripGenerateDTO;
import com.touristattraction.service.SubscriptionService;
import com.touristattraction.service.TripService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.utils.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 行程控制器
 */
@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;
    private final SubscriptionService subscriptionService;

    @PostMapping("/generate")
    public Result<Trip> generateTrip(@Valid @RequestBody TripGenerateDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        // 订阅配额拦截：免费用户每天 3 次行程生成
        if (userId != null && !subscriptionService.checkFeatureAccess(userId, "trip_generate")) {
            throw new BusinessException(429,
                    "今日行程生成次数已用完（免费版每天 3 次），升级会员后可继续使用。");
        }
        if (userId != null) {
            subscriptionService.incrementUsage(userId, "trip", 1);
            subscriptionService.recordUsage(userId, "行程生成");
        }
        return Result.success(tripService.generateTrip(userId, dto));
    }

    /** 分享广场：公开行程列表（匿名可读） */
    @GetMapping("/published")
    public Result<PageResult<Trip>> getPublishedTrips(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "12") int pageSize) {
        return Result.success(tripService.getPublishedTrips(pageNum, pageSize));
    }

    /** 分享页：公开行程详情（匿名可读） */
    @GetMapping("/published/{id}")
    public Result<Trip> getPublishedTrip(@PathVariable Long id) {
        return Result.success(tripService.getPublishedTripById(id));
    }

    /** 发布行程（仅所有者） */
    @PostMapping("/{id}/publish")
    public Result<Trip> publishTrip(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) throw new BusinessException(401, "请先登录后再发布行程");
        return Result.success(tripService.publishTrip(userId, id));
    }

    /** 复制行程：生成当前用户自己的新行程 */
    @PostMapping("/{id}/copy")
    public Result<Trip> copyTrip(@PathVariable Long id) {
        return Result.success(tripService.copyTrip(SecurityUtil.getCurrentUserId(), id));
    }

    /**
     * PDF 导出权益校验：免费用户无 pdf_export 权益，VIP 放行并记录调用。
     */
    @PostMapping("/{id}/export/pdf")
    public Result<Void> checkPdfExport(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId != null) {
            if (!subscriptionService.checkFeatureAccess(userId, "pdf_export")) {
                throw new BusinessException(403, "PDF 导出为会员权益，升级会员后可使用；免费用户可保存为图片。");
            }
            subscriptionService.recordUsage(userId, "行程导出PDF");
        }
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<Trip> getTrip(@PathVariable Long id) {
        Trip trip = tripService.getTripById(id);
        if (trip == null) throw new BusinessException(404, "行程不存在");
        Long userId = SecurityUtil.getCurrentUserId();
        // 个人行程读取必须校验归属；公开行程走 /api/trips/published/{id}
        if (userId == null || trip.getUserId() == null || !trip.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该行程");
        }
        return Result.success(trip);
    }

    @GetMapping
    public Result<List<Trip>> getMyTrips() {
        return Result.success(tripService.getTripsByUserId(SecurityUtil.getCurrentUserId()));
    }

    @PutMapping("/{id}")
    public Result<Trip> updateTrip(@PathVariable Long id, @RequestBody Trip trip) {
        return Result.success(tripService.updateTrip(SecurityUtil.getCurrentUserId(), id, trip));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTrip(@PathVariable Long id) {
        tripService.deleteTrip(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 自然语言微调行程（SSE 流式）
     */
    @PostMapping("/{id}/adjust")
    public SseEmitter adjustTrip(@PathVariable Long id, @Valid @RequestBody TripAdjustDTO dto) {
        return tripService.adjustTrip(SecurityUtil.getCurrentUserId(), id, dto.getInstruction());
    }

    /**
     * 获取行程版本链
     */
    @GetMapping("/{id}/versions")
    public Result<List<Trip>> getTripVersions(@PathVariable Long id) {
        return Result.success(tripService.getTripVersions(SecurityUtil.getCurrentUserId(), id));
    }
}
