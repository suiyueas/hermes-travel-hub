package com.touristattraction.system.controller;

import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.mapper.TravelogueMapper;
import com.touristattraction.mapper.TripMapper;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理端 — 仪表盘统计
 */
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final SpotMapper spotMapper;
    private final UserMapper userMapper;
    private final TravelogueMapper travelogueMapper;
    private final TripMapper tripMapper;

    @GetMapping
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("spotCount", spotMapper.count(new SpotQueryDTO()));
        stats.put("userCount", userMapper.findAll().size());
        stats.put("travelogueCount", travelogueMapper.findPublished(0, 9999).size());
        stats.put("tripCount", tripMapper.countAll());
        return Result.success(stats);
    }
}
