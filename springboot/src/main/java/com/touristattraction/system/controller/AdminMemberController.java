package com.touristattraction.system.controller;

import com.touristattraction.system.domain.MemberBenefit;
import com.touristattraction.system.domain.MemberLevel;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.domain.UserPointsLog;
import com.touristattraction.system.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 会员管理控制器 - 后台管理端
 */
@RestController
@RequestMapping("/api/admin/member")
@RequiredArgsConstructor
public class AdminMemberController {

    private final MemberService memberService;

    /**
     * 获取等级配置列表
     */
    @GetMapping("/levels")
    public Result<List<MemberLevel>> getLevels() {
        return Result.success(memberService.getMemberLevels());
    }

    /**
     * 获取单个等级配置
     */
    @GetMapping("/levels/{id}")
    public Result<MemberLevel> getLevel(@PathVariable Long id) {
        return Result.success(memberService.getMemberLevelById(id));
    }

    /**
     * 更新等级配置
     */
    @PutMapping("/levels/{id}")
    public Result<Void> updateLevel(@PathVariable Long id, @RequestBody MemberLevel memberLevel) {
        memberLevel.setId(id);
        memberService.updateMemberLevel(memberLevel);
        return Result.success();
    }

    /**
     * 获取权益配置列表
     */
    @GetMapping("/benefits")
    public Result<List<MemberBenefit>> getBenefits() {
        return Result.success(memberService.getMemberBenefits());
    }

    /**
     * 获取单个权益配置
     */
    @GetMapping("/benefits/{id}")
    public Result<MemberBenefit> getBenefit(@PathVariable Long id) {
        return Result.success(memberService.getMemberBenefitById(id));
    }

    /**
     * 更新权益配置
     */
    @PutMapping("/benefits/{id}")
    public Result<Void> updateBenefit(@PathVariable Long id, @RequestBody MemberBenefit memberBenefit) {
        memberBenefit.setId(id);
        memberService.updateMemberBenefit(memberBenefit);
        return Result.success();
    }

    /**
     * 获取等级权益配置
     */
    @GetMapping("/levels/{id}/benefits")
    public Result<List<Map<String, Object>>> getLevelBenefits(@PathVariable Long id) {
        return Result.success(memberService.getLevelBenefits(id));
    }

    /**
     * 更新等级权益配置
     */
    @PutMapping("/levels/{id}/benefits")
    public Result<Void> updateLevelBenefits(@PathVariable Long id, @RequestBody List<Map<String, Object>> benefits) {
        memberService.updateLevelBenefits(id, benefits);
        return Result.success();
    }

    /**
     * 获取会员数据看板
     */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> getDashboard() {
        return Result.success(memberService.getMemberDashboard());
    }

    /**
     * 查询积分日志
     */
    @GetMapping("/points-log")
    public Result<Map<String, Object>> getPointsLog(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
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
     * 手动调整用户积分
     */
    @PostMapping("/points/adjust")
    public Result<Void> adjustPoints(
            @RequestParam Long userId,
            @RequestParam Integer points,
            @RequestParam String description) {
        memberService.addPoints(userId, points, "ADMIN", null, description);
        return Result.success();
    }
}
