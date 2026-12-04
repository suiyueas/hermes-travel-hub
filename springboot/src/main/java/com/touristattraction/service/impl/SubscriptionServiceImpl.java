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
            // 无付费订阅：按会员等级权益配额校验（等级由积分自动升级）
            return checkMemberLevelFeatureAccess(userId, feature);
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
     * 无付费订阅用户的配额：优先取该用户会员等级配置的权益，
     * 以 ai_logs 中当天的真实调用记录为准，做到"超限真正拦截"。
     * 这样会员等级不再只是展示，升级后权益立即生效。
     */
    private boolean checkMemberLevelFeatureAccess(Long userId, String feature) {
        if (userId == null) return false;
        Map<String, Integer> benefits = getMemberLevelBenefits(userId);
        switch (feature) {
            case "ai_chat":
                int aiQuota = quotaOf(benefits, FREE_AI_QUOTA,
                        "AI_CHAT_PRO", "AI_CHAT_PLUS", "AI_CHAT_BASIC");
                long used = countAiChatToday(userId);
                return aiQuota == -1 || used < aiQuota;
            case "trip_generate":
                int tripQuota = quotaOf(benefits, FREE_TRIP_QUOTA,
                        "AI_TRIP_PRO", "AI_TRIP_PLUS", "AI_TRIP_BASIC");
                return tripQuota == -1 || countTodayByFunction(userId, "行程生成") < tripQuota;
            case "travelogue_generate":
                return countTodayByFunction(userId, "游记生成") < FREE_TRAVELOGUE_QUOTA;
            case "priority_support":
                // PRIORITY_CS 仅配置在金卡及以上等级
                return benefits.containsKey("PRIORITY_CS");
            case "pdf_export":
            case "no_watermark":
            case "expert_consult":
                // 这些是付费订阅专属权益，会员等级不覆盖
                return false;
            default:
                return false;
        }
    }

    /** 读取当前会员等级在 level_benefits 中配置的权益上限（-1 表示不限） */
    private Map<String, Integer> getMemberLevelBenefits(Long userId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT mb.benefit_code AS code, lb.benefit_limit AS limit_value "
                            + "FROM users u "
                            + "JOIN level_benefits lb ON lb.level_id = u.member_level_id "
                            + "JOIN member_benefits mb ON mb.id = lb.benefit_id "
                            + "WHERE u.id = ?", userId);
            Map<String, Integer> result = new HashMap<>();
            for (Map<String, Object> row : rows) {
                Object code = row.get("code");
                Object limit = row.get("limit_value");
                if (code != null && limit instanceof Number) {
                    result.put(code.toString(), ((Number) limit).intValue());
                }
            }
            return result;
        } catch (Exception e) {
            log.debug("查询会员等级权益失败，使用免费版默认配额", e);
            return Collections.emptyMap();
        }
    }

    /** 按优先级取第一个已配置的权益，没有则用默认值 */
    private static int quotaOf(Map<String, Integer> benefits, int defaultQuota, String... codes) {
        for (String code : codes) {
            Integer value = benefits.get(code);
            if (value != null) return value;
        }
        return defaultQuota;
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

    @Override
    public Map<String, Object> getQuotaUsage(Long userId) {
        Map<String, Object> result = new LinkedHashMap<>();
        UserSubscription subscription = getUserSubscription(userId);
        if (subscription != null) {
            SubscriptionPlan plan = getPlan(subscription.getPlanCode());
            if (plan == null) {
                plan = DEFAULT_PLANS.get(0);
            }
            // 付费订阅：以 user_subscriptions 累计用量为准
            result.put("ai_chat", buildQuota("ai_chat", "AI智能对话",
                    plan.getAiQuota(), subscription.getAiUsed()));
            result.put("trip_generate", buildQuota("trip_generate", "AI行程规划",
                    plan.getTripQuota(), subscription.getTripUsed()));
            result.put("travelogue_generate", buildQuota("travelogue_generate", "AI游记创作",
                    plan.getTravelogueQuota(), subscription.getTravelogueUsed()));
        } else {
            // 无付费订阅：按会员等级权益配额，已用量取 ai_logs 当日真实调用
            Map<String, Integer> benefits = getMemberLevelBenefits(userId);
            int aiQuota = quotaOf(benefits, FREE_AI_QUOTA,
                    "AI_CHAT_PRO", "AI_CHAT_PLUS", "AI_CHAT_BASIC");
            int tripQuota = quotaOf(benefits, FREE_TRIP_QUOTA,
                    "AI_TRIP_PRO", "AI_TRIP_PLUS", "AI_TRIP_BASIC");
            result.put("ai_chat", buildQuota("ai_chat", "AI智能对话",
                    aiQuota, countAiChatToday(userId)));
            result.put("trip_generate", buildQuota("trip_generate", "AI行程规划",
                    tripQuota, countTodayByFunction(userId, "行程生成")));
            result.put("travelogue_generate", buildQuota("travelogue_generate", "AI游记创作",
                    FREE_TRAVELOGUE_QUOTA, countTodayByFunction(userId, "游记生成")));
        }
        return result;
    }

    /** 组装单个功能的额度快照：limit 为 -1 表示不限 */
    private Map<String, Object> buildQuota(String code, String name, int limit, long used) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("code", code);
        item.put("name", name);
        item.put("limit", limit);
        item.put("used", used);
        item.put("unlimited", limit == -1);
        item.put("remaining", limit == -1 ? -1 : Math.max(0, limit - used));
        return item;
    }

    /** AI 对话当日用量：AI导游 + 对话式推荐合并统计，与配额拦截口径一致 */
    private long countAiChatToday(Long userId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_logs WHERE user_id = ? AND function IN ('AI导游', '对话式推荐') "
                        + "AND created_at >= CURDATE()", Long.class, userId);
        return count == null ? 0 : count;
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