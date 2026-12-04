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
        stats.put("pendingTravelogueCount",
                travelogueMapper.countByStatus("PENDING") + travelogueMapper.countByStatus("DRAFT"));
        stats.put("pendingCommentCount", count("SELECT COUNT(*) FROM comments WHERE status = 0 AND is_deleted = 0"));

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

        // 6. 真实近期动态，前端不再用总数伪造"实时"记录
        stats.put("recentActivities", recentActivities());

        return Result.success(stats);
    }

    /** 三类真实事件各取最近 2 条，合并后按时间倒序取前 5 条 */
    private List<Map<String, Object>> recentActivities() {
        List<Map<String, Object>> result = new ArrayList<>();
        collectActivities(result, "review", "新评价",
                "SELECT r.id, COALESCE(u.username, '匿名用户') AS subject, r.created_at AS ts "
                        + "FROM reviews r LEFT JOIN users u ON u.id = r.user_id "
                        + "WHERE r.is_deleted = 0 AND r.is_approved = 1 ORDER BY r.created_at DESC LIMIT 2");
        collectActivities(result, "travelogue", "新游记",
                "SELECT id, title AS subject, created_at AS ts FROM travelogues "
                        + "WHERE status = 'PUBLISHED' ORDER BY created_at DESC LIMIT 2");
        collectActivities(result, "user", "新用户",
                "SELECT id, username AS subject, created_at AS ts FROM users ORDER BY created_at DESC LIMIT 2");
        result.sort((a, b) -> Long.compare(toLong(b.get("timestamp")), toLong(a.get("timestamp"))));
        return result.size() > 5 ? new ArrayList<>(result.subList(0, 5)) : result;
    }

    private void collectActivities(List<Map<String, Object>> target, String type, String label, String sql) {
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql)) {
            long ts = toLong(row.get("ts"));
            if (ts <= 0) continue; // 时间无法解析才跳过，正常日期一律保留
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", type);
            item.put("label", label);
            item.put("subject", row.get("subject") == null ? "—" : row.get("subject"));
            item.put("id", row.get("id"));
            item.put("timestamp", ts);
            target.add(item);
        }
    }

    /** 兼容 java.util.Date / java.sql.Timestamp / LocalDateTime / 数字时间戳 */
    private static long toLong(Object value) {
        if (value instanceof java.util.Date) {
            return ((java.util.Date) value).getTime();
        }
        if (value instanceof java.time.LocalDateTime) {
            return ((java.time.LocalDateTime) value)
                    .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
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
