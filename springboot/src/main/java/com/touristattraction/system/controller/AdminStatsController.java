package com.touristattraction.system.controller;

import com.touristattraction.entity.dto.CultureQueryDTO;
import com.touristattraction.entity.dto.FoodQueryDTO;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.mapper.AiLogMapper;
import com.touristattraction.mapper.CultureMapper;
import com.touristattraction.mapper.FoodMapper;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.mapper.TravelogueMapper;
import com.touristattraction.mapper.TripMapper;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端 — 仪表盘统计（单一聚合接口）
 * 看板所有卡片与图表都来自 GET /api/admin/stats，避免前端多次分散请求。
 */
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final SpotMapper spotMapper;
    private final FoodMapper foodMapper;
    private final CultureMapper cultureMapper;
    private final TravelogueMapper travelogueMapper;
    private final TripMapper tripMapper;
    private final AiLogMapper aiLogMapper;
    private final JdbcTemplate jdbcTemplate;

    @GetMapping
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        // 1. 基础总量
        stats.put("spotCount", spotMapper.count(new SpotQueryDTO()));
        stats.put("foodCount", foodMapper.count(new FoodQueryDTO()));
        stats.put("cultureCount", cultureMapper.count(new CultureQueryDTO()));
        stats.put("travelogueCount", travelogueMapper.findPublished(0, 9999).size());
        stats.put("tripCount", tripMapper.countAll());
        stats.put("userCount", count("SELECT COUNT(*) FROM users"));
        stats.put("reviewCount", count("SELECT COUNT(*) FROM reviews WHERE is_approved = 1 AND is_deleted = 0"));
        stats.put("pendingReviewCount", count("SELECT COUNT(*) FROM reviews WHERE is_approved = 0 AND is_deleted = 0"));

        // 2. 趋势：近 7 天新增用户 / 新建行程（按天补齐，便于前端画图）
        // 注意：MySQL 8 默认 ONLY_FULL_GROUP_BY，SELECT 表达式必须与 GROUP BY 一致
        Map<String, Long> userTrend = queryDaily("SELECT DATE_FORMAT(created_at, '%m-%d') d, COUNT(*) c FROM users " +
                "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) GROUP BY DATE_FORMAT(created_at, '%m-%d')");
        Map<String, Long> tripTrend = queryDaily("SELECT DATE_FORMAT(created_at, '%m-%d') d, COUNT(*) c FROM trips " +
                "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) GROUP BY DATE_FORMAT(created_at, '%m-%d')");
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String day = new java.text.SimpleDateFormat("MM-dd").format(
                    new java.util.Date(System.currentTimeMillis() - i * 86400000L));
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("day", day);
            point.put("users", userTrend.getOrDefault(day, 0L));
            point.put("trips", tripTrend.getOrDefault(day, 0L));
            trend.add(point);
        }
        stats.put("trend", trend);

        // 3. 留存估算：近 30 天注册且有行程/收藏/评价活动的用户占比
        long newUsers = count("SELECT COUNT(*) FROM users WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)");
        long activeNewUsers = count("SELECT COUNT(DISTINCT u.id) FROM users u WHERE u.created_at >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
                "AND (EXISTS (SELECT 1 FROM trips t WHERE t.user_id = u.id AND t.created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)) " +
                "OR EXISTS (SELECT 1 FROM favorites f WHERE f.user_id = u.id AND f.created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)) " +
                "OR EXISTS (SELECT 1 FROM reviews r WHERE r.user_id = u.id AND r.created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)))");
        Map<String, Object> retention = new HashMap<>();
        retention.put("newUsers", newUsers);
        retention.put("activeNewUsers", activeNewUsers);
        retention.put("rate", newUsers == 0 ? 0 : Math.round(activeNewUsers * 1000.0 / newUsers) / 10.0);
        retention.put("note", "估算：近30天注册用户中，近7天有行程/收藏/评价活动的比例");
        stats.put("retention", retention);

        // 4. 转化估算：有收藏的用户中同时创建过行程的比例
        long favoriteUsers = count("SELECT COUNT(DISTINCT user_id) FROM favorites");
        long convertedUsers = count("SELECT COUNT(DISTINCT f.user_id) FROM favorites f " +
                "WHERE EXISTS (SELECT 1 FROM trips t WHERE t.user_id = f.user_id)");
        Map<String, Object> conversion = new HashMap<>();
        conversion.put("favoriteUsers", favoriteUsers);
        conversion.put("convertedUsers", convertedUsers);
        conversion.put("rate", favoriteUsers == 0 ? 0 : Math.round(convertedUsers * 1000.0 / favoriteUsers) / 10.0);
        stats.put("conversion", conversion);

        // 5. AI 调用量
        Map<String, Object> ai = new HashMap<>();
        ai.put("total", aiLogMapper.count());
        ai.put("today", aiLogMapper.countToday());
        ai.put("daily", aiLogMapper.countByDayLast7());
        stats.put("ai", ai);

        return Result.success(stats);
    }

    private long count(String sql) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    private Map<String, Long> queryDaily(String sql) {
        Map<String, Long> result = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql)) {
            Object day = row.get("d");
            Object c = row.get("c");
            if (day != null && c != null) result.put(day.toString(), ((Number) c).longValue());
        }
        return result;
    }
}
