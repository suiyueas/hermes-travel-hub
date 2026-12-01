package com.touristattraction.system.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.domain.*;
import com.touristattraction.system.domain.vo.AdminNotificationVO;
import com.touristattraction.system.mapper.*;
import com.touristattraction.system.service.NotificationAdminService;
import com.touristattraction.system.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationAdminServiceImpl implements NotificationAdminService {
    private final NotificationTaskMapper taskMapper;
    private final NotificationUserGroupMapper userGroupMapper;
    private final NotificationSendLogMapper sendLogMapper;
    private final NotificationService notificationService;
    private final UserMapper userMapper;
    private final NotificationMapper notificationMapper;
    private final NotificationActionLogMapper actionLogMapper;
    private final ObjectMapper objectMapper;

    @Override public NotificationTask createTask(NotificationTask task, Long creatorId) {
        task.setCreatedBy(creatorId);
        task.setStatus(task.getScheduledAt() != null ? 1 : 0);
        taskMapper.insert(task);
        return task;
    }

    @Override public NotificationTask getTask(Long id) { return taskMapper.findById(id); }

    @Override public List<NotificationTask> getTasks(int pageNum, int pageSize, Integer status, String type, String keyword) {
        return taskMapper.findAll((pageNum - 1) * pageSize, pageSize, status, type, keyword);
    }

    @Override public int getTaskCount(Integer status, String type, String keyword) {
        return taskMapper.count(status, type, keyword);
    }

    @Override public void updateTask(NotificationTask task) { taskMapper.update(task); }

    @Override public void cancelTask(Long id) { taskMapper.updateStatus(id, 4); }

    @Override @Transactional
    public void executeTask(Long id) {
        NotificationTask task = taskMapper.findById(id);
        if (task == null) return;
        taskMapper.updateStatus(id, 2);
        try {
            List<User> users = getTargetUsers(task);
            taskMapper.updateTargetCount(id, users.size());
            if (users.isEmpty()) { taskMapper.updateStatus(id, 3); return; }
            List<NotificationSendLog> logs = new ArrayList<>();
            int sent = 0;
            for (User user : users) {
                Long notifId = notificationService.sendNotification(user.getId(), task.getNotificationType(),
                    task.getTitle(), task.getContent(), task.getJumpUrl(), task.getJumpType(), null, null);
                if (notifId == null) {
                    // 用户关闭了该类通知，不产生发送日志
                    continue;
                }
                sent++;
                NotificationSendLog log = new NotificationSendLog();
                log.setTaskId(task.getId());
                log.setUserId(user.getId());
                log.setNotificationId(notifId);
                log.setChannel("in_app");
                log.setStatus(1);
                logs.add(log);
                if (logs.size() >= 100) { sendLogMapper.batchInsert(logs); logs.clear(); }
            }
            if (!logs.isEmpty()) sendLogMapper.batchInsert(logs);
            taskMapper.incrementSentCount(id, sent);
            taskMapper.updateStatus(id, 3);
        } catch (Exception e) {
            log.error("任务{}发送失败", id, e);
            taskMapper.updateStatus(id, 5);
        }
    }

    private List<User> getTargetUsers(NotificationTask task) {
        String targetType = task.getTargetType();
        String condition = task.getTargetCondition();

        if (targetType == null || targetType.isBlank() || "all".equals(targetType)) {
            return userMapper.findAll();
        }

        // 指定用户：条件为逗号分隔的用户ID
        if ("specific".equals(targetType)) {
            if (condition == null || condition.isBlank()) return Collections.emptyList();
            List<Long> ids = Arrays.stream(condition.split("[,，\\s]+"))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .map(s -> { try { return Long.valueOf(s); } catch (NumberFormatException e) { return null; } })
                    .filter(java.util.Objects::nonNull).toList();
            return ids.isEmpty() ? Collections.emptyList() : userMapper.findByIds(ids);
        }

        // 按常去城市：条件为城市名
        if ("city".equals(targetType)) {
            if (condition == null || condition.isBlank()) return Collections.emptyList();
            return userMapper.findByCity(condition.trim());
        }

        // 用户组：真正的筛选条件来自用户组配置的 condition_config
        if ("group".equals(targetType)) {
            String groupCode = condition;
            NotificationUserGroup group = userGroupMapper.findAll().stream()
                    .filter(g -> Objects.equals(g.getGroupCode(), groupCode))
                    .findFirst().orElse(null);
            if (group == null) {
                log.warn("任务{}指定的用户组不存在: {}", task.getId(), groupCode);
                return Collections.emptyList();
            }
            condition = group.getConditionConfig();
        }

        Map<String, Object> cfg = parseCondition(condition);
        String role = asString(cfg.get("role"));
        Integer memberLevelId = asInt(cfg.get("memberLevelId"));
        Integer minPoints = asInt(cfg.get("minPoints"));
        Integer registeredDays = asInt(cfg.get("registeredDays"));

        // 按角色：条件为 USER / ADMIN
        if ("role".equals(targetType)) {
            role = (condition == null || condition.isBlank()) ? "USER" : condition.trim().toUpperCase();
        }

        // 简写：条件只有一个数字时，按目标类型解释（如 member -> 会员等级ID）
        if (cfg.isEmpty() && condition != null && !condition.isBlank() && !"role".equals(targetType)) {
            Integer value = asInt(condition);
            if (value != null) {
                switch (targetType) {
                    case "member" -> memberLevelId = value;
                    case "points" -> minPoints = value;
                    case "new" -> registeredDays = value;
                    default -> log.warn("任务{}使用了未知的目标类型: {}", task.getId(), targetType);
                }
            }
        }

        return userMapper.findByCondition(role, memberLevelId, minPoints, registeredDays);
    }

    private Map<String, Object> parseCondition(String condition) {
        if (condition == null || condition.isBlank()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(condition, Map.class);
        } catch (Exception e) {
            // 非 JSON 的纯数字/字符串按简写处理
            return Collections.emptyMap();
        }
    }

    private Integer asInt(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).intValue();
        try { return Integer.valueOf(value.toString().trim()); } catch (Exception e) { return null; }
    }

    private String asString(Object value) {
        return value == null ? null : value.toString().trim();
    }

    @Override public List<NotificationUserGroup> getUserGroups() { return userGroupMapper.findAll(); }
    @Override public NotificationUserGroup getUserGroup(Long id) { return userGroupMapper.findById(id); }
    @Override public void saveUserGroup(NotificationUserGroup group) {
        if (group.getId() != null) userGroupMapper.update(group);
        else userGroupMapper.insert(group);
    }
    @Override public void deleteUserGroup(Long id) { userGroupMapper.deleteById(id); }

    @Override public Map<String, Object> getDashboard() {
        Map<String, Object> d = new HashMap<>();
        List<NotificationTask> tasks = taskMapper.findAll(0, 1000, null, null, null);
        d.put("totalSent", tasks.stream().filter(t -> t.getStatus() == 3).count());
        d.put("pendingCount", tasks.stream().filter(t -> t.getStatus() == 1).count());
        d.put("totalReach", tasks.stream().mapToInt(t -> t.getTargetCount() != null ? t.getTargetCount() : 0).sum());
        return d;
    }

    @Override public List<NotificationSendLog> getSendLogs(Long taskId, int pageNum, int pageSize) {
        return sendLogMapper.findByTaskId(taskId, (pageNum - 1) * pageSize, pageSize);
    }

    // ============ 用户通知查询 ============

    @Override
    public Map<String, Object> getUserNotifications(Long userId, String status, String type,
                                                      String startDate, String endDate,
                                                      List<Long> userIds, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<AdminNotificationVO> records = notificationMapper.findForAdmin(
                userId, status, type, startDate, endDate, userIds, offset, pageSize);
        int total = notificationMapper.countForAdmin(
                userId, status, type, startDate, endDate, userIds);
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    @Override
    public List<User> searchUsers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return userMapper.findAll().stream().limit(20).collect(java.util.stream.Collectors.toList());
        }
        return userMapper.findByKeyword(keyword.trim());
    }

    @Override
    public Map<String, Object> getUserNotificationStats(Long userId) {
        Map<String, Object> stats = notificationMapper.countGroupByStatus(userId);
        if (stats == null) {
            stats = new HashMap<>();
            stats.put("total", 0);
            stats.put("unread", 0);
            stats.put("read", 0);
            stats.put("deleted", 0);
            return stats;
        }
        // MySQL SUM/COUNT 可能返回 Long 或 BigDecimal，统一转 int
        stats.put("total", toInt(stats.get("total")));
        stats.put("unread", toInt(stats.get("unread")));
        stats.put("read", toInt(stats.get("read")));
        stats.put("deleted", toInt(stats.get("deleted")));
        return stats;
    }

    private int toInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Integer) return (Integer) val;
        if (val instanceof Long) return ((Long) val).intValue();
        if (val instanceof BigDecimal) return ((BigDecimal) val).intValue();
        return 0;
    }

    @Override
    @Transactional
    public void adminMarkUserNotificationRead(Long notificationId, Long adminUserId) {
        notificationMapper.adminMarkAsRead(notificationId);
        Notification notification = notificationMapper.findById(notificationId);
        if (notification != null) {
            NotificationActionLog log = new NotificationActionLog();
            log.setNotificationId(notificationId);
            log.setUserId(adminUserId);
            log.setActionType("read");
            actionLogMapper.insert(log);
        }
    }

    @Override
    @Transactional
    public void adminRestoreUserNotification(Long notificationId, Long adminUserId) {
        notificationMapper.restoreById(notificationId);
        NotificationActionLog log = new NotificationActionLog();
        log.setNotificationId(notificationId);
        log.setUserId(adminUserId);
        log.setActionType("restore");
        actionLogMapper.insert(log);
    }

    @Override
    @Transactional
    public void adminDeleteUserNotification(Long notificationId, Long adminUserId) {
        notificationMapper.adminDeleteById(notificationId);
        NotificationActionLog log = new NotificationActionLog();
        log.setNotificationId(notificationId);
        log.setUserId(adminUserId);
        log.setActionType("delete");
        actionLogMapper.insert(log);
    }

    @Override
    public byte[] exportUserNotifications(Long userId, String startDate, String endDate) {
        List<AdminNotificationVO> records = notificationMapper.findForAdmin(
                userId, null, null, startDate, endDate, null, 0, 10000);
        StringBuilder sb = new StringBuilder();
        sb.append("\uFEFF");
        sb.append("ID,用户ID,用户名,通知类型,标题,状态,创建时间,来源任务\n");
        for (AdminNotificationVO n : records) {
            String statusLabel = n.getIsActive() == 0 ? "已删除" : (n.getIsRead() == 1 ? "已读" : "未读");
            sb.append(n.getId()).append(",");
            sb.append(n.getUserId()).append(",");
            sb.append(escapeCsv(n.getUsername())).append(",");
            sb.append(escapeCsv(n.getNotificationType())).append(",");
            sb.append(escapeCsv(n.getTitle())).append(",");
            sb.append(statusLabel).append(",");
            sb.append(n.getCreatedAt() != null ? n.getCreatedAt().toString() : "").append(",");
            sb.append(escapeCsv(n.getTaskName())).append("\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
