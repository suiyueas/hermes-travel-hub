package com.touristattraction.controller;

import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.SpotService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * 管理端 — 景点管理
 */
@RestController
@RequestMapping("/api/admin/spots")
@RequiredArgsConstructor
public class AdminSpotController {

    private final SpotMapper spotMapper;
    private final SpotService spotService;

    @GetMapping
    public Result<PageResult<SpotVO>> listSpots(SpotQueryDTO query) {
        return Result.success(spotService.searchSpots(query));
    }

    @PostMapping
    public Result<Spot> createSpot(@RequestBody Spot spot) {
        spot.setRating(BigDecimal.ZERO);
        spotMapper.insert(spot);
        return Result.success(spot);
    }

    @PutMapping("/{id}")
    public Result<Spot> updateSpot(@PathVariable Long id, @RequestBody Spot spot) {
        spot.setId(id);
        spotMapper.update(spot);
        return Result.success(spotMapper.findById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteSpot(@PathVariable Long id) {
        spotMapper.deleteById(id);
        return Result.success();
    }
}
