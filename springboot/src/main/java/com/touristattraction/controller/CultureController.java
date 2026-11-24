package com.touristattraction.controller;

import com.touristattraction.entity.dto.CultureQueryDTO;
import com.touristattraction.entity.vo.CultureVO;
import com.touristattraction.service.CultureService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文化体验控制器
 */
@RestController
@RequestMapping("/api/cultures")
@RequiredArgsConstructor
public class CultureController {

    private final CultureService cultureService;

    @GetMapping
    public Result<PageResult<CultureVO>> searchCultures(CultureQueryDTO query) {
        return Result.success(cultureService.searchCultures(query));
    }

    @GetMapping("/{id}")
    public Result<CultureVO> getCultureById(@PathVariable Long id) {
        // 增加浏览量
        cultureService.incrementViews(id);
        return Result.success(cultureService.getCultureById(id));
    }

    @GetMapping("/category/{category}")
    public Result<List<CultureVO>> getCulturesByCategory(@PathVariable String category,
                                                          @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(cultureService.getCulturesByCategory(category, limit));
    }

    @GetMapping("/spot/{spotId}")
    public Result<List<CultureVO>> getCulturesBySpotId(@PathVariable Long spotId) {
        return Result.success(cultureService.getCulturesBySpotId(spotId));
    }
}
