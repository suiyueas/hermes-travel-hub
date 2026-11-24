package com.touristattraction.system.service;

import com.touristattraction.system.domain.*;
import com.touristattraction.system.domain.vo.AdminNotificationVO;
import java.util.List;
import java.util.Map;

public interface NotificationAdminService {
    // 任务管理
    NotificationTask createTask(NotificationTask task, Long creatorId);
    NotificationTask getTask(Long id);
    List<NotificationTask> getTasks(int pageNum, int pageSize, Integer status, String type, String keyword);
    int getTaskCount(Integer status, String type, String keyword);
    void updateTask(NotificationTask task);
    void cancelTask(Long id);
    void executeTask(Long id);

    // 用户组管理
    List<NotificationUserGroup> getUserGroups();
    NotificationUserGroup getUserGroup(Long id);
    void saveUserGroup(NotificationUserGroup group);
    void deleteUserGroup(Long id);

    // 看板统计
    Map<String, Object> getDashboard();

    // 发送日志
    List<NotificationSendLog> getSendLogs(Long taskId, int pageNum, int pageSize);

    // ============ 用户通知查询（管理员视角） ============

    /** 查询用户通知列表 */
    Map<String, Object> getUserNotifications(Long userId, String status, String type,
                                               String startDate, String endDate,
                                               List<Long> userIds, int pageNum, int pageSize);

    /** 搜索用户 */
    List<User> searchUsers(String keyword);

    /** 获取用户通知统计 */
    Map<String, Object> getUserNotificationStats(Long userId);

    /** 管理员标记通知为已读 */
    void adminMarkUserNotificationRead(Long notificationId, Long adminUserId);

    /** 管理员恢复用户已删除的通知 */
    void adminRestoreUserNotification(Long notificationId, Long adminUserId);

    /** 管理员删除用户通知 */
    void adminDeleteUserNotification(Long notificationId, Long adminUserId);

    /** 导出用户通知（返回CSV字节） */
    byte[] exportUserNotifications(Long userId, String startDate, String endDate);
}
