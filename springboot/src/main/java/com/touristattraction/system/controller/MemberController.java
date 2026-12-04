package com.touristattraction.system.controller;

import com.touristattraction.service.SubscriptionService;
import com.touristattraction.system.domain.MemberLevel;
import com.touristattraction.system.domain.UserPointsLog;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.service.MemberService;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 会员控制器 - 用户端
 */
@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final SubscriptionService subscriptionService;

    /**
     * 获取用户会员信息
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> getMemberInfo() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(memberService.getUserMemberInfo(userId));
    }

    /**
     * 获取所有等级列表
     */
    @GetMapping("/levels")
    public Result<List<MemberLevel>> getMemberLevels() {
        return Result.success(memberService.getMemberLevels());
    }

    /**
     * 获取用户可用权益
     */
    @GetMapping("/benefits")
    public Result<List<Map<String, Object>>> getUserBenefits() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(memberService.getUserBenefits(userId));
    }

    /**
     * 获取用户积分日志
     */
    @GetMapping("/points-log")
    public Result<Map<String, Object>> getPointsLog(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long userId = SecurityUtil.getCurrentUserId();
        List<UserPointsLog> logs = memberService.getUserPointsLog(userId, pageNum, pageSize);
        int total = memberService.getUserPointsLogCount(userId);
        
        Map<String, Object> result = Map.of(
            "records", logs,
            "total", total,
            "pageNum", pageNum,
            "pageSize", pageSize
        );
        return Result.success(result);
    }

    /**
     * 获取今日额度使用情况（只读）：当前已用 / 剩余。
     * 已用量以 ai_logs 当日真实调用为准，与功能入口的配额拦截口径一致。
     */
    @GetMapping("/quota")
    public Result<Map<String, Object>> getQuotaUsage() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(subscriptionService.getQuotaUsage(userId));
    }
}