package com.touristattraction.controller;

import com.touristattraction.entity.dto.RecommendChatDTO;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.service.RecommendService;
import com.touristattraction.service.SubscriptionService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.QuotaUtil;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 推荐控制器
 */
@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;
    private final SubscriptionService subscriptionService;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 对话式推荐（SSE 流式）
     */
    @PostMapping("/chat")
    public SseEmitter chatRecommend(@RequestBody RecommendChatDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        // 订阅配额拦截：与 AI 导游共用每日 AI 次数
        if (userId != null && !subscriptionService.checkFeatureAccess(userId, "ai_chat")) {
            return QuotaUtil.quotaDeniedSse("AI 推荐对话", 10);
        }
        if (userId != null) {
            subscriptionService.incrementUsage(userId, "ai", 1);
        }
        return recommendService.chatRecommend(dto, userId);
    }

    /**
     * 结构化推荐
     */
    @PostMapping("/structured")
    public Result<List<SpotVO>> structuredRecommend(@RequestBody SpotQueryDTO query) {
        return Result.success(recommendService.structuredRecommend(query));
    }

    /**
     * 画像推荐（猜你喜欢）
     */
    @GetMapping("/profile")
    public Result<List<SpotVO>> profileRecommend(@RequestParam(defaultValue = "10") Integer limit) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(recommendService.profileRecommend(userId, limit));
    }

    /**
     * 获取推荐理由
     */
    @GetMapping("/reasons")
    public Result<List<String>> getRecommendReasons(@RequestParam Long spotId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(recommendService.getRecommendReasons(userId, spotId));
    }

    /**
     * 提交推荐反馈（不感兴趣）
     */
    @PostMapping("/feedback")
    public Result<Void> submitFeedback(@RequestBody Map<String, Object> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        Long spotId = Long.valueOf(body.get("spotId").toString());
        String reason = (String) body.get("reason");
        recommendService.submitFeedback(userId, spotId, reason);
        return Result.success();
    }

    /**
     * 口碑榜单：按评分 / 审核通过评价数 / 收藏数计算排名与可解释标签。
     * 表名与列名由 contentType 白名单映射，避免拼接外部输入。
     */
    @GetMapping("/leaderboard")
    public Result<List<Map<String, Object>>> leaderboard(
            @RequestParam(defaultValue = "spot") String contentType,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "local") String rule,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "12") Integer limit) {

        String type = "food".equals(contentType) ? "food" : "culture".equals(contentType) ? "culture" : "spot";
        String table = switch (type) {
            case "food" -> "foods";
            case "culture" -> "cultures";
            default -> "spots";
        };
        String nameCol = "culture".equals(type) ? "title" : "name";
        String cityCol = "culture".equals(type) ? "region" : "city";
        int size = Math.max(1, Math.min(limit == null ? 12 : limit, 50));

        StringBuilder sql = new StringBuilder()
                .append("SELECT c.id, c.").append(nameCol).append(" AS name, c.").append(cityCol).append(" AS city, ")
                .append("COALESCE(c.rating,0) AS rating, COALESCE(c.review_count,0) AS reviewCount, ")
                .append("(SELECT COUNT(*) FROM favorites f WHERE f.item_type = ? AND f.item_id = c.id) AS favoriteCount, ")
                .append("c.images AS images FROM ").append(table).append(" c WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        params.add(type);

        if (city != null && !city.isBlank()) {
            sql.append("AND c.").append(cityCol).append(" = ? ");
            params.add(city);
        }
        // 分类筛选与探索页一致：按 category / tags 模糊匹配
        if (category != null && !category.isBlank()) {
            sql.append("AND (c.category LIKE CONCAT('%', ?, '%') OR c.tags LIKE CONCAT('%', ?, '%')) ");
            params.add(category);
            params.add(category);
        }

        // 规则过滤始终生效，与用户是否选择排序无关
        if ("hidden".equals(rule)) {
            sql.append("AND COALESCE(c.review_count,0) BETWEEN 1 AND 5 AND COALESCE(c.rating,0) >= 4.0 ");
        } else if ("verified".equals(rule)) {
            sql.append("AND COALESCE(c.review_count,0) >= 3 AND COALESCE(c.rating,0) >= 4.0 ");
        }

        // 用户显式选择排序时优先采用；否则按榜单规则默认排序
        String userSort = sortBy == null ? "" : sortBy;
        if ("rating".equals(userSort)) {
            sql.append("ORDER BY COALESCE(c.rating,0) DESC, c.review_count DESC, c.id DESC ");
        } else if ("newest".equals(userSort)) {
            sql.append("ORDER BY c.id DESC ");
        } else if ("quiet".equals(userSort) || "crowd".equals(userSort)) {
            sql.append("ORDER BY COALESCE(c.review_count,0) ASC, COALESCE(c.rating,0) DESC, c.id DESC ");
        } else if ("hidden".equals(rule)) {
            sql.append("ORDER BY c.rating DESC, c.review_count ASC, c.id DESC ");
        } else if ("verified".equals(rule)) {
            sql.append("ORDER BY c.rating DESC, c.review_count DESC, c.id DESC ");
        } else if ("hot".equals(rule)) {
            sql.append("ORDER BY c.rating DESC, c.review_count DESC, c.id DESC ");
        } else {
            sql.append("ORDER BY favoriteCount DESC, c.review_count DESC, c.rating DESC, c.id DESC ");
        }
        sql.append("LIMIT ?");
        params.add(size);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        for (Map<String, Object> row : rows) {
            double rating = ((Number) row.getOrDefault("rating", 0)).doubleValue();
            long reviews = ((Number) row.getOrDefault("reviewCount", 0)).longValue();
            long favorites = ((Number) row.getOrDefault("favoriteCount", 0)).longValue();
            List<String> tags = new ArrayList<>();
            if (favorites >= 3 && reviews >= 2) tags.add("本地人常去");
            if (rating >= 4.3 && reviews >= 1 && reviews <= 5) tags.add("小众宝藏");
            if (reviews >= 3 && rating >= 4.0) tags.add("真实点评认证");
            row.put("tags", tags);
        }
        return Result.success(rows);
    }
}
