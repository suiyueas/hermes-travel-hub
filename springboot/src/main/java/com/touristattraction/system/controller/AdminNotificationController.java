package com.touristattraction.system.controller;

import com.touristattraction.system.domain.*;
import com.touristattraction.system.service.NotificationAdminService;
import com.touristattraction.system.service.NotificationService;
import com.touristattraction.system.utils.AdminSecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {

    private final NotificationService notificationService;
    private final NotificationAdminService adminService;

    @GetMapping("/tasks")
    public Result<Map<String, Object>> getTasks(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {
        List<NotificationTask> tasks = adminService.getTasks(pageNum, pageSize, status, type, keyword);
        int total = adminService.getTaskCount(status, type, keyword);
        Map<String, Object> r = new HashMap<>();
        r.put("records", tasks);
        r.put("total", total);
        r.put("pageNum", pageNum);
        r.put("pageSize", pageSize);
        return Result.success(r);
    }

    @GetMapping("/tasks/{id}")
    public Result<NotificationTask> getTask(@PathVariable Long id) {
        return Result.success(adminService.getTask(id));
    }

    @PostMapping("/tasks")
    public Result<NotificationTask> createTask(@RequestBody NotificationTask task) {
        return Result.success(adminService.createTask(task, null));
    }

    @PutMapping("/tasks/{id}")
    public Result<Void> updateTask(@PathVariable Long id, @RequestBody NotificationTask task) {
        task.setId(id);
        adminService.updateTask(task);
        return Result.success();
    }

    @PostMapping("/tasks/{id}/execute")
    public Result<Void> executeTask(@PathVariable Long id) {
        adminService.executeTask(id);
        return Result.success();
    }

    @PostMapping("/tasks/{id}/cancel")
    public Result<Void> cancelTask(@PathVariable Long id) {
        adminService.cancelTask(id);
        return Result.success();
    }

    @GetMapping("/groups")
    public Result<List<NotificationUserGroup>> getGroups() {
        return Result.success(adminService.getUserGroups());
    }

    @GetMapping("/groups/{id}")
    public Result<NotificationUserGroup> getGroup(@PathVariable Long id) {
        return Result.success(adminService.getUserGroup(id));
    }

    @PostMapping("/groups")
    public Result<Void> saveGroup(@RequestBody NotificationUserGroup g) {
        adminService.saveUserGroup(g);
        return Result.success();
    }

    @PutMapping("/groups/{id}")
    public Result<Void> updateGroup(@PathVariable Long id, @RequestBody NotificationUserGroup g) {
        g.setId(id);
        adminService.saveUserGroup(g);
        return Result.success();
    }

    @DeleteMapping("/groups/{id}")
    public Result<Void> deleteGroup(@PathVariable Long id) {
        adminService.deleteUserGroup(id);
        return Result.success();
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> getDashboard() {
        return Result.success(adminService.getDashboard());
    }

    @GetMapping("/tasks/{id}/logs")
    public Result<List<NotificationSendLog>> getLogs(@PathVariable Long id,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(adminService.getSendLogs(id, pageNum, pageSize));
    }

    @PostMapping("/send")
    public Result<Void> sendNotification(@RequestBody Map<String, Object> request) {
        Long userId = Long.valueOf(request.get("userId").toString());
        notificationService.sendNotification(userId,
                request.get("type").toString(),
                request.get("title").toString(),
                request.get("content").toString(),
                request.get("jumpUrl") != null ? request.get("jumpUrl").toString() : null,
                request.get("jumpTarget") != null ? request.get("jumpTarget").toString() : "_self",
                null, null);
        return Result.success();
    }

    @PostMapping("/send-batch")
    public Result<Void> sendBatch(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Long> ids = (List<Long>) request.get("userIds");
        String type = request.get("type").toString();
        String title = request.get("title").toString();
        String content = request.get("content").toString();
        for (Long uid : ids) {
            notificationService.sendNotification(uid, type, title, content, null, "_self", null, null);
        }
        return Result.success();
    }

    // ================================================================
    // 用户通知查询（管理员视角）
    // ================================================================

    /** 获取用户通知列表 */
    @GetMapping("/users")
    public Result<Map<String, Object>> getUserNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String userIds,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<Long> uidList = null;
        if (userIds != null && !userIds.trim().isEmpty()) {
            uidList = Arrays.stream(userIds.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Long::valueOf)
                    .collect(java.util.stream.Collectors.toList());
        }
        return Result.success(adminService.getUserNotifications(
                userId, status, type, startDate, endDate, uidList, pageNum, pageSize));
    }

    /** 搜索用户 */
    @GetMapping("/users/search")
    public Result<List<User>> searchUsers(@RequestParam String keyword) {
        return Result.success(adminService.searchUsers(keyword));
    }

    /** 获取用户通知统计 */
    @GetMapping("/users/{userId}/stats")
    public Result<Map<String, Object>> getUserNotificationStats(@PathVariable Long userId) {
        return Result.success(adminService.getUserNotificationStats(userId));
    }

    /** 管理员标记通知为已读 */
    @PutMapping("/users/{notificationId}/mark-read")
    public Result<Void> adminMarkUserNotificationRead(@PathVariable Long notificationId) {
        Long adminUserId = AdminSecurityUtil.getCurrentAdminId();
        adminService.adminMarkUserNotificationRead(notificationId, adminUserId);
        return Result.success();
    }

    /** 管理员恢复已删除通知 */
    @PutMapping("/users/{notificationId}/restore")
    public Result<Void> adminRestoreUserNotification(@PathVariable Long notificationId) {
        Long adminUserId = AdminSecurityUtil.getCurrentAdminId();
        adminService.adminRestoreUserNotification(notificationId, adminUserId);
        return Result.success();
    }

    /** 管理员删除通知 */
    @DeleteMapping("/users/{notificationId}")
    public Result<Void> adminDeleteUserNotification(@PathVariable Long notificationId) {
        Long adminUserId = AdminSecurityUtil.getCurrentAdminId();
        adminService.adminDeleteUserNotification(notificationId, adminUserId);
        return Result.success();
    }

    /** 导出用户通知 */
    @GetMapping("/users/export")
    public ResponseEntity<byte[]> exportUserNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        byte[] csvData = adminService.exportUserNotifications(userId, startDate, endDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=user_notifications_" + System.currentTimeMillis() + ".csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvData);
    }
}