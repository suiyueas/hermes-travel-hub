package com.touristattraction.controller;

import com.touristattraction.entity.dto.DetailSection;
import com.touristattraction.service.ContentDetailService;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理端 — 结构化详细介绍（景点/美食/文化共用）
 */
@RestController
@RequestMapping("/api/admin/content")
@RequiredArgsConstructor
// 显式声明：详细介绍的生成/批量补全仅管理员可用（普通用户 JWT 无 ROLE_ADMIN）
@PreAuthorize("hasRole('ADMIN')")
public class AdminContentDetailController {

    private final ContentDetailService contentDetailService;

    /** 读取已保存的详细介绍分段 */
    @GetMapping("/{type}/{id}/detail")
    public Result<List<DetailSection>> getDetail(@PathVariable String type, @PathVariable Long id) {
        String json = contentDetailService.loadSaved(type, id);
        return Result.success(contentDetailService.parse(json));
    }

    /** 调用 DeepSeek 生成并保存详细介绍 */
    @PostMapping("/{type}/{id}/generate-detail")
    public Result<List<DetailSection>> generateDetail(@PathVariable String type, @PathVariable Long id) {
        return Result.success(contentDetailService.generateAndSave(type, id));
    }

    /** 批量补全尚未填写详细介绍的内容（最多 50 条） */
    @PostMapping("/{type}/generate-missing")
    public Result<Integer> generateMissing(@PathVariable String type) {
        return Result.success(contentDetailService.generateMissing(type, 50));
    }
}
