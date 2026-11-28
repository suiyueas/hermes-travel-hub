package com.touristattraction.service.impl;

import com.touristattraction.entity.SubscriptionPlan;
import com.touristattraction.entity.UserSubscription;
import com.touristattraction.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订阅服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final JdbcTemplate jdbcTemplate;

    // 免费版每日配额（与 subscription_plans 中 free 套餐保持一致）
    private static final int FREE_AI_QUOTA = 10;
    private static final int FREE_TRIP_QUOTA = 3;
    private static final int FREE_TRAVELOGUE_QUOTA = 1;

    // 预定义套餐
    private static final List<SubscriptionPlan> DEFAULT_PLANS = Arrays.asList(
        createPlan("free", "免费版", "基础功能体验", 0, 0, 10, 3, 1, false, false, false, false),
        createPlan("basic", "基础版", "适合轻度旅行者", 29, 299, 50, 10, 5, true, true, false, false),
        createPlan("pro", "专业版", "适合旅行达人", 79, 799, 200, 50, 20, false, true, true, false),
        createPlan("enterprise", "企业版", "适合旅行团队", 199, 1999, -1, -1, -1, false, true, true, true)
    );

    @Override
    public List<SubscriptionPlan> getAvailablePlans() {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM subscription_plans WHERE is_active = 1 ORDER BY sort_order");
            return rows.stream().map(this::mapToPlan).collect(Collectors.toList());
        } catch (Exception e) {
            log.debug("查询套餐表失败，使用默认套餐", e);
            return DEFAULT_PLANS;
        }
    }

    @Override
    public SubscriptionPlan getPlan(String planCode) {
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT * FROM subscription_plans WHERE plan_code = ? AND is_active = 1", planCode);
            return mapToPlan(row);
        } catch (Exception e) {
            return DEFAULT_PLANS.stream()
                .filter(p -> p.getPlanCode().equals(planCode))
                .findFirst()
                .orElse(DEFAULT_PLANS.get(0));
        }
    }

    @Override
    public UserSubscription getUserSubscription(Long userId) {
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT * FROM user_subscriptions WHERE user_id = ? AND status = 'active' ORDER BY created_at DESC LIMIT 1",
                userId);
            return mapToSubscription(row);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean checkFeatureAccess(Long userId, String feature) {
        UserSubscription subscription = getUserSubscription(userId);
        if (subscription == null) {
            // 免费用户：按当天真实调用记录计算剩余配额
            return checkFreeFeatureAccess(userId, feature);
        }

        SubscriptionPlan plan = getPlan(subscription.getPlanCode());
        if (plan == null) return false;

        switch (feature) {
            case "ai_chat":
                return plan.getAiQuota() == -1 || subscription.getAiUsed() < plan.getAiQuota();
            case "trip_generate":
                return plan.getTripQuota() == -1 || subscription.getTripUsed() < plan.getTripQuota();
            case "travelogue_generate":
                return plan.getTravelogueQuota() == -1 || subscription.getTravelogueUsed() < plan.getTravelogueQuota();
            case "pdf_export":
                return plan.getHasPdfExport();
            case "no_watermark":
                return !plan.getHasWatermark();
            case "priority_support":
                return plan.getHasPrioritySupport();
            case "expert_consult":
                return plan.getHasExpertConsult();
            default:
                return false;
        }
    }

    @Override
    public void incrementUsage(Long userId, String featureType, int amount) {
        try {
            UserSubscription subscription = getUserSubscription(userId);
            if (subscription == null) return;

            switch (featureType) {
                case "ai":
                    jdbcTemplate.update(
                        "UPDATE user_subscriptions SET ai_used = ai_used + ? WHERE id = ?",
                        amount, subscription.getId());
                    break;
                case "trip":
                    jdbcTemplate.update(
                        "UPDATE user_subscriptions SET trip_used = trip_used + ? WHERE id = ?",
                        amount, subscription.getId());
                    break;
                case "travelogue":
                    jdbcTemplate.update(
                        "UPDATE user_subscriptions SET travelogue_used = travelogue_used + ? WHERE id = ?",
                        amount, subscription.getId());
                    break;
            }
        } catch (Exception e) {
            log.error("增加配额使用量失败: userId={}, featureType={}", userId, featureType, e);
        }
    }

    @Override
    public UserSubscription createSubscription(Long userId, String planCode, String paymentMethod) {
        try {
            SubscriptionPlan plan = getPlan(planCode);
            if (plan == null) throw new IllegalArgumentException("套餐不存在");

            UserSubscription subscription = new UserSubscription();
            subscription.setUserId(userId);
            subscription.setPlanId(plan.getId());
            subscription.setPlanCode(planCode);
            subscription.setStatus("active");
            subscription.setAiUsed(0);
            subscription.setTripUsed(0);
            subscription.setTravelogueUsed(0);
            subscription.setStartDate(LocalDateTime.now());
            subscription.setEndDate(LocalDateTime.now().plusMonths(1));
            subscription.setNextBillingDate(LocalDateTime.now().plusMonths(1));
            subscription.setPaymentMethod(paymentMethod);

            jdbcTemplate.update(
                "INSERT INTO user_subscriptions (user_id, plan_id, plan_code, status, ai_used, trip_used, " +
                "travelogue_used, start_date, end_date, next_billing_date, payment_method) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                userId, plan.getId(), planCode, "active", 0, 0, 0,
                subscription.getStartDate(), subscription.getEndDate(),
                subscription.getNextBillingDate(), paymentMethod);

            log.info("创建订阅: userId={}, planCode={}", userId, planCode);
            return subscription;
        } catch (Exception e) {
            log.error("创建订阅失败: userId={}, planCode={}", userId, planCode, e);
            throw new RuntimeException("创建订阅失败", e);
        }
    }

    @Override
    public void cancelSubscription(Long userId) {
        try {
            jdbcTemplate.update(
                "UPDATE user_subscriptions SET status = 'cancelled' WHERE user_id = ? AND status = 'active'",
                userId);
            log.info("取消订阅: userId={}", userId);
        } catch (Exception e) {
            log.error("取消订阅失败: userId={}", userId, e);
        }
    }

    @Override
    public Map<String, Object> getSubscriptionStatistics() {
        Map<String, Object> stats = new HashMap<>();
        try {
            Integer totalSubscribers = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM user_subscriptions WHERE status = 'active'",
                Integer.class);
            stats.put("totalSubscribers", totalSubscribers);

            List<Map<String, Object>> planDistribution = jdbcTemplate.queryForList(
                "SELECT plan_code, COUNT(*) as count FROM user_subscriptions WHERE status = 'active' GROUP BY plan_code");
            stats.put("planDistribution", planDistribution);

            Double totalRevenue = jdbcTemplate.queryForObject(
                "SELECT SUM(sp.price) FROM user_subscriptions us " +
                "INNER JOIN subscription_plans sp ON us.plan_id = sp.id WHERE us.status = 'active'",
                Double.class);
            stats.put("monthlyRevenue", totalRevenue != null ? totalRevenue : 0);
        } catch (Exception e) {
            log.error("获取订阅统计失败", e);
        }
        return stats;
    }

    @Override
    public List<UserSubscription> getSubscriptionHistory(Long userId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM user_subscriptions WHERE user_id = ? ORDER BY created_at DESC", userId);
            return rows.stream().map(this::mapToSubscription).collect(Collectors.toList());
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /**
     * 免费用户配额：以 ai_logs 中当天的真实调用记录为准。
     * 这样无需为每个免费用户建立订阅记录，也能做到"超限真正拦截"。
     */
    private boolean checkFreeFeatureAccess(Long userId, String feature) {
        if (userId == null) return false;
        switch (feature) {
            case "ai_chat":
                Long aiUsed = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM ai_logs WHERE user_id = ? AND function IN ('AI导游', '对话式推荐') "
                                + "AND created_at >= CURDATE()", Long.class, userId);
                return aiUsed != null && aiUsed < FREE_AI_QUOTA;
            case "trip_generate":
                Long tripUsed = countTodayByFunction(userId, "行程生成");
                return tripUsed < FREE_TRIP_QUOTA;
            case "travelogue_generate":
                Long travelogueUsed = countTodayByFunction(userId, "游记生成");
                return travelogueUsed < FREE_TRAVELOGUE_QUOTA;
            case "pdf_export":
            case "no_watermark":
            case "priority_support":
            case "expert_consult":
                return false;
            default:
                return false;
        }
    }

    private long countTodayByFunction(Long userId, String functionName) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_logs WHERE user_id = ? AND function = ? AND created_at >= CURDATE()",
                Long.class, userId, functionName);
        return count == null ? 0 : count;
    }

    @Override
    public void recordUsage(Long userId, String functionName) {
        if (userId == null) return;
        try {
            jdbcTemplate.update(
                    "INSERT INTO ai_logs (user_id, `function`, model, prompt_tokens, completion_tokens, "
                            + "latency_ms, success, request_summary) VALUES (?, ?, 'quota', 0, 0, 0, 1, ?)",
                    userId, functionName, "配额消耗: " + functionName);
        } catch (Exception e) {
            log.error("记录功能调用日志失败: userId={}, function={}", userId, functionName, e);
        }
    }

    private static SubscriptionPlan createPlan(String code, String name, String description,
                                        double price, double annualPrice, int aiQuota,
                                        int tripQuota, int travelogueQuota,
                                        boolean hasWatermark, boolean hasPdfExport,
                                        boolean hasPrioritySupport, boolean hasExpertConsult) {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setPlanCode(code);
        plan.setPlanName(name);
        plan.setDescription(description);
        plan.setAiQuota(aiQuota);
        plan.setTripQuota(tripQuota);
        plan.setTravelogueQuota(travelogueQuota);
        plan.setHasWatermark(hasWatermark);
        plan.setHasPdfExport(hasPdfExport);
        plan.setHasPrioritySupport(hasPrioritySupport);
        plan.setHasExpertConsult(hasExpertConsult);
        plan.setIsActive(true);
        return plan;
    }

    private SubscriptionPlan mapToPlan(Map<String, Object> row) {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setId(((Number) row.get("id")).longValue());
        plan.setPlanCode((String) row.get("plan_code"));
        plan.setPlanName((String) row.get("plan_name"));
        plan.setDescription((String) row.get("description"));
        plan.setAiQuota(row.get("ai_quota") != null ? ((Number) row.get("ai_quota")).intValue() : 0);
        plan.setTripQuota(row.get("trip_quota") != null ? ((Number) row.get("trip_quota")).intValue() : 0);
        plan.setTravelogueQuota(row.get("travelogue_quota") != null ? ((Number) row.get("travelogue_quota")).intValue() : 0);
        plan.setHasWatermark(row.get("has_watermark") != null && (Boolean) row.get("has_watermark"));
        plan.setHasPdfExport(row.get("has_pdf_export") != null && (Boolean) row.get("has_pdf_export"));
        plan.setHasPrioritySupport(row.get("has_priority_support") != null && (Boolean) row.get("has_priority_support"));
        plan.setHasExpertConsult(row.get("has_expert_consult") != null && (Boolean) row.get("has_expert_consult"));
        plan.setIsActive(row.get("is_active") != null && (Boolean) row.get("is_active"));
        return plan;
    }

    private UserSubscription mapToSubscription(Map<String, Object> row) {
        UserSubscription sub = new UserSubscription();
        sub.setId(((Number) row.get("id")).longValue());
        sub.setUserId(((Number) row.get("user_id")).longValue());
        sub.setPlanId(((Number) row.get("plan_id")).longValue());
        sub.setPlanCode((String) row.get("plan_code"));
        sub.setStatus((String) row.get("status"));
        sub.setAiUsed(row.get("ai_used") != null ? ((Number) row.get("ai_used")).intValue() : 0);
        sub.setTripUsed(row.get("trip_used") != null ? ((Number) row.get("trip_used")).intValue() : 0);
        sub.setTravelogueUsed(row.get("travelogue_used") != null ? ((Number) row.get("travelogue_used")).intValue() : 0);
        return sub;
    }
}
