package com.touristattraction.controller;

import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.service.SpotService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 景点控制器
 */
@RestController
@RequestMapping("/api/spots")
@RequiredArgsConstructor
public class SpotController {

    private final SpotService spotService;

    @GetMapping
    public Result<PageResult<SpotVO>> searchSpots(SpotQueryDTO query) {
        return Result.success(spotService.searchSpots(query));
    }

    @GetMapping("/{id}")
    public Result<SpotVO> getSpotById(@PathVariable Long id) {
        return Result.success(spotService.getSpotById(id));
    }

    @GetMapping("/hot")
    public Result<List<SpotVO>> getHotSpots(@RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(spotService.getHotSpots(limit));
    }

    @GetMapping("/tag/{tag}")
    public Result<List<SpotVO>> getSpotsByTag(@PathVariable String tag,
                                               @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(spotService.getSpotsByTag(tag, limit));
    }
}
