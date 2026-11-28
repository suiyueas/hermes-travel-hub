package com.touristattraction.controller;

import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 公开的内容统计接口。
 *
 * 用于替换前端写死/随机的展示数字：详情页收藏/想去数、首页"用户分享"数。
 * "想去" 统计取自收藏夹中名为「想去」的清单；未产生数据时即为 0，不再伪造。
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class ContentStatsController {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 单个内容的互动统计。
     *
     * @param type spot / food / culture
     * @param id   内容 ID
     */
    @GetMapping("/content")
    public Result<Map<String, Object>> contentStats(@RequestParam String type, @RequestParam Long id) {
        Map<String, Object> stats = new HashMap<>();
        Long favoriteCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM favorites WHERE item_type = ? AND item_id = ?", Long.class, type, id);
        Long wantGoCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM favorites WHERE item_type = ? AND item_id = ? AND list_name = '想去'",
                Long.class, type, id);
        Long reviewCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reviews WHERE content_type = ? AND content_id = ? AND is_approved = 1",
                Long.class, type, id);
        stats.put("favoriteCount", favoriteCount == null ? 0 : favoriteCount);
        stats.put("wantGoCount", wantGoCount == null ? 0 : wantGoCount);
        stats.put("reviewCount", reviewCount == null ? 0 : reviewCount);
        return Result.success(stats);
    }

    /**
     * 平台公开统计（首页展示用）。
     */
    @GetMapping("/public")
    public Result<Map<String, Object>> publicStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("users", count("SELECT COUNT(*) FROM users"));
        stats.put("spots", count("SELECT COUNT(*) FROM spots"));
        stats.put("cities", count("SELECT COUNT(DISTINCT city) FROM spots WHERE city IS NOT NULL AND city <> ''"));
        stats.put("foods", count("SELECT COUNT(*) FROM foods"));
        stats.put("cultures", count("SELECT COUNT(*) FROM cultures"));
        stats.put("travelogues", count("SELECT COUNT(*) FROM travelogues WHERE status = 'PUBLISHED'"));
        stats.put("reviews", count("SELECT COUNT(*) FROM reviews WHERE is_approved = 1"));
        return Result.success(stats);
    }

    private long count(String sql) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }
}
