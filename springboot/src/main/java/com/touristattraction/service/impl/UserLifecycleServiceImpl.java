package com.touristattraction.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.UserSegment;
import com.touristattraction.entity.UserLifecycleEvent;
import com.touristattraction.service.UserLifecycleService;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.mapper.UserMapper;
import com.touristattraction.system.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户分群与生命周期管理服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserLifecycleServiceImpl implements UserLifecycleService {

    private final JdbcTemplate jdbcTemplate;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final MemberService memberService;

    // 预定义的用户分群
    private static final List<UserSegment> DEFAULT_SEGMENTS = Arrays.asList(
        createSegment("new_user", "新用户", "注册7天内的用户",
            Map.of("registerDays", 7), Map.of("action", "guide_tutorial")),
        createSegment("active_user", "活跃用户", "30天内有登录的用户",
            Map.of("loginDays", 30), Map.of("action", "recommend_new_features")),
        createSegment("dormant_user", "沉睡用户", "30天以上未登录的用户",
            Map.of("noLoginDays", 30), Map.of("action", "send_reactivation_notification")),
        createSegment("high_value_user", "高价值用户", "出行次数>5的用户",
            Map.of("minTrips", 5), Map.of("action", "offer_vip_benefits")),
        createSegment("planner_user", "规划型用户", "经常使用行程规划的用户",
            Map.of("minTrips", 3, "preference", "planning"), Map.of("action", "recommend_trip_planning_tools")),
        createSegment("explorer_user", "探索型用户", "经常浏览景点美食的用户",
            Map.of("minViews", 50), Map.of("action", "recommend_offbeat_destinations")),
        createSegment("social_user", "社交型用户", "经常发布游记评论的用户",
            Map.of("minPosts", 5), Map.of("action", "invite_to_community_events"))
    );

    @Override
    public List<UserSegment> getActiveSegments() {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM user_segments WHERE is_active = 1 ORDER BY sort_order");
            return rows.stream().map(this::mapToSegment).collect(Collectors.toList());
        } catch (Exception e) {
            log.debug("查询用户分群表失败，使用默认分群", e);
            return DEFAULT_SEGMENTS;
        }
    }

    @Override
    public List<UserSegment> getUserSegments(Long userId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT us.* FROM user_segments us " +
                "INNER JOIN user_segment_mapping usm ON us.id = usm.segment_id " +
                "WHERE usm.user_id = ? AND us.is_active = 1", userId);
            return rows.stream().map(this::mapToSegment).collect(Collectors.toList());
        } catch (Exception e) {
            log.debug("查询用户分群映射失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<String> calculateUserSegments(Long userId) {
        List<String> segments = new ArrayList<>();

        try {
            User user = userMapper.findById(userId);
            if (user == null) return segments;

            // 检查是否为新用户
            if (user.getCreatedAt() != null) {
                long daysSinceRegister = java.time.Duration.between(
                    user.getCreatedAt(), LocalDateTime.now()).toDays();
                if (daysSinceRegister <= 7) {
                    segments.add("new_user");
                }
            }

            // 检查是否为活跃用户（这里简化处理，实际应该查询登录记录）
            // 检查是否有行程记录
            Integer tripCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trips WHERE user_id = ?", Integer.class, userId);
            if (tripCount != null && tripCount > 0) {
                segments.add("active_user");
            }
            if (tripCount != null && tripCount > 5) {
                segments.add("high_value_user");
            }

            // 检查是否有游记发布
            Integer travelogueCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM travelogues WHERE user_id = ? AND status = 'PUBLISHED'",
                Integer.class, userId);
            if (travelogueCount != null && travelogueCount > 5) {
                segments.add("social_user");
            }

        } catch (Exception e) {
            log.error("计算用户分群失败: userId={}", userId, e);
        }

        return segments;
    }

    @Override
    public void recordEvent(Long userId, String eventType, Map<String, Object> eventData) {
        try {
            String eventJson = objectMapper.writeValueAsString(eventData);

            // 计算触发的分群
            List<String> segments = calculateUserSegments(userId);
            String segmentCode = segments.isEmpty() ? "general" : segments.get(0);

            // 确定执行的动作
            String action = determineAction(eventType, segments);

            jdbcTemplate.update(
                "INSERT INTO user_lifecycle_events (user_id, event_type, event_data, segment_code, action, is_processed) " +
                "VALUES (?, ?, ?, ?, ?, 0)",
                userId, eventType, eventJson, segmentCode, action);

            log.info("记录用户生命周期事件: userId={}, eventType={}, segments={}", userId, eventType, segments);
        } catch (Exception e) {
            log.error("记录用户生命周期事件失败: userId={}, eventType={}", userId, eventType, e);
        }
    }

    @Override
    public List<UserLifecycleEvent> getUserEvents(Long userId, int limit) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM user_lifecycle_events WHERE user_id = ? ORDER BY created_at DESC LIMIT ?",
                userId, limit);
            return rows.stream().map(this::mapToEvent).collect(Collectors.toList());
        } catch (Exception e) {
            log.debug("查询用户生命周期事件失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<Long> detectChurnRiskUsers(int daysSinceLastLogin) {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysSinceLastLogin);
            List<Long> userIds = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM trips WHERE created_at < ? " +
                "AND user_id NOT IN (SELECT user_id FROM trips WHERE created_at >= ?)",
                Long.class, cutoffDate, cutoffDate);
            return userIds;
        } catch (Exception e) {
            log.error("检测流失风险用户失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<Long> detectReactivatableUsers() {
        try {
            // 检测30-90天未登录但曾经活跃的用户
            LocalDateTime ninetyDaysAgo = LocalDateTime.now().minusDays(90);
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

            List<Long> userIds = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM trips " +
                "WHERE created_at BETWEEN ? AND ? " +
                "AND user_id NOT IN (SELECT user_id FROM trips WHERE created_at > ?)",
                Long.class, ninetyDaysAgo, thirtyDaysAgo, thirtyDaysAgo);
            return userIds;
        } catch (Exception e) {
            log.error("检测可激活用户失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public Map<String, Object> getCheckinStatus(Long userId) {
        Map<String, Object> status = new HashMap<>();
        if (userId == null) return status;
        status.put("checkedInToday", false);
        status.put("streak", 0);
        status.put("maxStreak", 0);
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT last_checkin_date, checkin_streak, max_checkin_streak FROM users WHERE id = ?", userId);
            if (rows.isEmpty()) return status;
            Map<String, Object> row = rows.get(0);
            Date last = (Date) row.get("last_checkin_date");
            int streak = toInt(row.get("checkin_streak"));
            // 断签一天以上则当前连签视为 0
            if (last != null && last.toLocalDate().isBefore(LocalDate.now().minusDays(1))) streak = 0;
            status.put("checkedInToday", last != null && last.toLocalDate().equals(LocalDate.now()));
            status.put("streak", streak);
            status.put("maxStreak", toInt(row.get("max_checkin_streak")));
        } catch (Exception e) {
            log.debug("查询签到状态失败", e);
        }
        return status;
    }

    @Override
    @Transactional
    public Map<String, Object> checkin(Long userId) {
        if (userId == null) throw new BusinessException(401, "请先登录后再签到");
        LocalDate today = LocalDate.now();
        Map<String, Object> result = new HashMap<>();

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT last_checkin_date, checkin_streak, max_checkin_streak, member_level_id FROM users WHERE id = ?", userId);
        if (rows.isEmpty()) throw new BusinessException(404, "用户不存在");
        Map<String, Object> row = rows.get(0);
        Date last = (Date) row.get("last_checkin_date");
        if (last != null && last.toLocalDate().equals(today)) {
            result.put("alreadyCheckedIn", true);
            result.put("streak", toInt(row.get("checkin_streak")));
            result.put("points", 0);
            result.put("totalPoints", memberService.getUserMemberInfo(userId).get("currentPoints"));
            return result;
        }

        int previousStreak = toInt(row.get("checkin_streak"));
        int streak = (last != null && last.toLocalDate().equals(today.minusDays(1))) ? previousStreak + 1 : 1;
        int maxStreak = Math.max(toInt(row.get("max_checkin_streak")), streak);
        int points = 10 + Math.min(streak - 1, 7) * 2; // 连签奖励，最高 +24

        jdbcTemplate.update(
                "UPDATE users SET last_checkin_date = ?, checkin_streak = ?, max_checkin_streak = ? WHERE id = ?",
                Date.valueOf(today), streak, maxStreak, userId);
        jdbcTemplate.update(
                "INSERT INTO user_checkin (user_id, checkin_date, streak, points) VALUES (?, ?, ?, ?)",
                userId, Date.valueOf(today), streak, points);

        Long levelBefore = row.get("member_level_id") == null ? 1L : ((Number) row.get("member_level_id")).longValue();
        memberService.addPoints(userId, points, "TASK", "CHECKIN-" + today, "每日签到 +" + points + "（连签 " + streak + " 天）");
        recordEvent(userId, "checkin", Map.of("streak", streak, "points", points));

        Map<String, Object> info = memberService.getUserMemberInfo(userId);
        Object currentLevel = info.get("currentLevel");
        Long levelAfter = currentLevel instanceof Map ? toLong(((Map<?, ?>) currentLevel).get("id")) : null;
        result.put("alreadyCheckedIn", false);
        result.put("points", points);
        result.put("streak", streak);
        result.put("maxStreak", maxStreak);
        result.put("totalPoints", info.get("currentPoints"));
        result.put("levelUp", levelAfter != null && !levelAfter.equals(levelBefore));
        result.put("level", info.get("currentLevel"));
        return result;
    }

    private int toInt(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private Long toLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    @Override
    public Map<String, Object> getSegmentStatistics() {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 总用户数
            Integer totalUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users", Integer.class);
            stats.put("totalUsers", totalUsers);

            // 各分群用户数
            List<Map<String, Object>> segmentCounts = jdbcTemplate.queryForList(
                "SELECT us.segment_name, COUNT(usm.user_id) as user_count " +
                "FROM user_segments us " +
                "LEFT JOIN user_segment_mapping usm ON us.id = usm.segment_id " +
                "WHERE us.is_active = 1 " +
                "GROUP BY us.id, us.segment_name");
            stats.put("segmentCounts", segmentCounts);

            // 新用户数（7天内注册）
            Integer newUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)",
                Integer.class);
            stats.put("newUsers", newUsers);

            // 活跃用户数（30天内有行程）
            Integer activeUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM trips WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)",
                Integer.class);
            stats.put("activeUsers", activeUsers);

            // 高价值用户（出行次数 > 5）
            Integer highValueUsers = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_travel_profiles WHERE total_trips > 5",
                    Integer.class);
            stats.put("highValueUsers", highValueUsers == null ? 0 : highValueUsers);

        } catch (Exception e) {
            log.error("获取分群统计失败", e);
            stats.put("error", e.getMessage());
        }

        return stats;
    }

    @Override
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    public void updateSegmentUserCounts() {
        log.info("开始更新用户分群统计...");
        try {
            List<UserSegment> segments = getActiveSegments();
            for (UserSegment segment : segments) {
                try {
                    List<String> userIds = new ArrayList<>();
                    // 根据分群条件查询用户
                    switch (segment.getSegmentCode()) {
                        case "new_user":
                            jdbcTemplate.queryForList(
                                "SELECT id FROM users WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)")
                                .forEach(row -> userIds.add(row.get("id").toString()));
                            break;
                        case "active_user":
                            jdbcTemplate.queryForList(
                                "SELECT DISTINCT user_id FROM trips WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)")
                                .forEach(row -> userIds.add(row.get("user_id").toString()));
                            break;
                        case "high_value_user":
                            jdbcTemplate.queryForList(
                                "SELECT user_id FROM trips GROUP BY user_id HAVING COUNT(*) > 5")
                                .forEach(row -> userIds.add(row.get("user_id").toString()));
                            break;
                    }

                    // 更新用户数
                    jdbcTemplate.update(
                        "UPDATE user_segments SET user_count = ? WHERE id = ?",
                        userIds.size(), segment.getId());

                } catch (Exception e) {
                    log.error("更新分群用户数失败: segment={}", segment.getSegmentCode(), e);
                }
            }
            log.info("用户分群统计更新完成");
        } catch (Exception e) {
            log.error("更新用户分群统计失败", e);
        }
    }

    private String determineAction(String eventType, List<String> segments) {
        if (segments.contains("new_user")) {
            return "send_welcome_guide";
        }
        if (segments.contains("dormant_user")) {
            return "send_reactivation_notification";
        }
        if (segments.contains("high_value_user")) {
            return "offer_exclusive_benefits";
        }
        return "general_engagement";
    }

    private static UserSegment createSegment(String code, String name, String description,
                                      Map<String, Object> criteria, Map<String, Object> strategy) {
        UserSegment segment = new UserSegment();
        segment.setSegmentCode(code);
        segment.setSegmentName(name);
        segment.setDescription(description);
        segment.setIsActive(true);
        return segment;
    }

    private UserSegment mapToSegment(Map<String, Object> row) {
        UserSegment segment = new UserSegment();
        segment.setId(((Number) row.get("id")).longValue());
        segment.setSegmentCode((String) row.get("segment_code"));
        segment.setSegmentName((String) row.get("segment_name"));
        segment.setDescription((String) row.get("description"));
        segment.setUserCount(row.get("user_count") != null ? ((Number) row.get("user_count")).intValue() : 0);
        segment.setIsActive(row.get("is_active") != null && (Boolean) row.get("is_active"));
        return segment;
    }

    private UserLifecycleEvent mapToEvent(Map<String, Object> row) {
        UserLifecycleEvent event = new UserLifecycleEvent();
        event.setId(((Number) row.get("id")).longValue());
        event.setUserId(((Number) row.get("user_id")).longValue());
        event.setEventType((String) row.get("event_type"));
        event.setEventData((String) row.get("event_data"));
        event.setSegmentCode((String) row.get("segment_code"));
        event.setAction((String) row.get("action"));
        event.setIsProcessed(row.get("is_processed") != null && (Boolean) row.get("is_processed"));
        return event;
    }
}
