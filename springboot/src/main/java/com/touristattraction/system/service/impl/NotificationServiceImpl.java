package com.touristattraction.system.service.impl;

import com.touristattraction.system.domain.Notification;
import com.touristattraction.system.domain.UserNotificationSetting;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.mapper.NotificationMapper;
import com.touristattraction.system.mapper.UserNotificationSettingMapper;
import com.touristattraction.system.service.NotificationService;
import com.touristattraction.system.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通知服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;
    private final UserNotificationSettingMapper userNotificationSettingMapper;
    private final NotificationWebSocketHandler webSocketHandler;

    @Override
    @Transactional
    public Long sendNotification(Long userId, String type, String title, String content,
                                 String jumpUrl, String jumpTarget, String sourceId, String sourceType) {
        UserNotificationSetting settings = userNotificationSettingMapper.findByUserId(userId);
        // 用户关闭某类型通知 = 静默通知：仍然入库、计入未读，但不做实时推送打扰
        boolean silent = settings != null && !isNotificationEnabled(settings, type);

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setNotificationType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setJumpUrl(jumpUrl);
        notification.setJumpTarget(jumpTarget != null ? jumpTarget : "_self");
        notification.setSourceId(sourceId);
        notification.setSourceType(sourceType);
        notification.setPriority("P2");
        notification.setShowDesktop(0);
        notification.setIsRead(0);
        notification.setIsHandled(0);
        notification.setIsActive(1);

        notificationMapper.insert(notification);
        if (!silent) {
            webSocketHandler.push(userId, notification);
        } else {
            log.debug("用户{}已关闭{}类型通知，已静默入库", userId, type);
        }
        log.info("发送通知给用户{}: {}{}", userId, title, silent ? "（静默）" : "");
        return notification.getId();
    }

    @Override
    @Transactional
    public void sendDesktopNotification(Long userId, String type, String title, String content,
                                        String jumpUrl, String sourceId, String sourceType) {
        UserNotificationSetting settings = userNotificationSettingMapper.findByUserId(userId);
        // 关闭该类型 = 静默：仍入库，但不弹桌面、不推 WebSocket
        boolean silent = settings != null && !isNotificationEnabled(settings, type);
        boolean showDesktop = !silent && settings != null
                && settings.getEnableDesktop() != null && settings.getEnableDesktop() == 1;

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setNotificationType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setJumpUrl(jumpUrl);
        notification.setJumpTarget("_self");
        notification.setSourceId(sourceId);
        notification.setSourceType(sourceType);
        notification.setPriority("P1");
        notification.setShowDesktop(showDesktop ? 1 : 0);
        notification.setIsRead(0);
        notification.setIsHandled(0);
        notification.setIsActive(1);

        notificationMapper.insert(notification);
        if (!silent) {
            webSocketHandler.push(userId, notification);
        }
        log.info("发送桌面通知给用户{}: {}{}", userId, title, silent ? "（静默）" : "");
    }

    @Override
    public List<Notification> getUserNotifications(Long userId, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        return notificationMapper.findByUserId(userId, offset, pageSize);
    }

    @Override
    public List<Notification> getUserNotificationsByType(Long userId, String type, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        return notificationMapper.findByUserIdAndType(userId, type, offset, pageSize);
    }

    @Override
    public List<Notification> getUnreadNotifications(Long userId, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        return notificationMapper.findUnreadByUserId(userId, offset, pageSize);
    }

    @Override
    public int getUnreadCount(Long userId) {
        return notificationMapper.countUnreadByUserId(userId);
    }

    @Override
    public Map<String, Integer> getUnreadCountByType(Long userId) {
        Map<String, Integer> countMap = new HashMap<>();
        String[] types = {"order", "member", "system", "interact", "operate", "ai", "audit", "security", "content"};
        for (String type : types) {
            int count = notificationMapper.countUnreadByUserIdAndType(userId, type);
            if (count > 0) {
                countMap.put(type, count);
            }
        }
        return countMap;
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationMapper.findById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            throw new BusinessException(404, "通知不存在");
        }
        // 用 equals 比较，避免 is_read 为 NULL 时拆箱抛出 NPE 导致标记失败
        if (Integer.valueOf(0).equals(notification.getIsRead())) {
            notificationMapper.markAsRead(notificationId);
        }
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        notificationMapper.markAllAsRead(userId);
    }

    @Override
    @Transactional
    public void deleteNotification(Long notificationId, Long userId) {
        Notification notification = notificationMapper.findById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            throw new BusinessException(404, "通知不存在");
        }
        notificationMapper.deleteById(notificationId);
    }

    @Override
    public UserNotificationSetting getNotificationSettings(Long userId) {
        UserNotificationSetting settings = userNotificationSettingMapper.findByUserId(userId);
        if (settings == null) {
            initNotificationSettings(userId);
            settings = userNotificationSettingMapper.findByUserId(userId);
        }
        return settings;
    }

    @Override
    @Transactional
    public void updateNotificationSettings(Long userId, UserNotificationSetting settings) {
        UserNotificationSetting existing = userNotificationSettingMapper.findByUserId(userId);
        if (existing == null) {
            settings.setUserId(userId);
            userNotificationSettingMapper.insert(settings);
        } else {
            settings.setUserId(userId);
            userNotificationSettingMapper.update(settings);
        }
    }

    @Override
    @Transactional
    public void initNotificationSettings(Long userId) {
        UserNotificationSetting existing = userNotificationSettingMapper.findByUserId(userId);
        if (existing == null) {
            UserNotificationSetting settings = new UserNotificationSetting();
            settings.setUserId(userId);
            settings.setEnableOrder(1);
            settings.setEnableMember(1);
            settings.setEnableSystem(1);
            settings.setEnableInteract(1);
            settings.setEnableOperate(0);
            settings.setEnableAi(1);
            settings.setEnableAudit(1);
            settings.setEnableSecurity(1);
            settings.setEnableContent(1);
            settings.setEnableDesktop(0);
            settings.setEnableEmail(0);
            settings.setEnableQuietHours(1);
            userNotificationSettingMapper.insert(settings);
            log.info("初始化用户{}的通知设置", userId);
        }
    }

    private boolean isNotificationEnabled(UserNotificationSetting settings, String type) {
        return switch (type) {
            case "order" -> settings.getEnableOrder() != null && settings.getEnableOrder() == 1;
            case "member" -> settings.getEnableMember() != null && settings.getEnableMember() == 1;
            case "system" -> settings.getEnableSystem() != null && settings.getEnableSystem() == 1;
            case "interact" -> settings.getEnableInteract() != null && settings.getEnableInteract() == 1;
            case "operate" -> settings.getEnableOperate() != null && settings.getEnableOperate() == 1;
            case "ai" -> settings.getEnableAi() != null && settings.getEnableAi() == 1;
            case "audit" -> settings.getEnableAudit() == null || settings.getEnableAudit() == 1;
            case "security" -> settings.getEnableSecurity() == null || settings.getEnableSecurity() == 1;
            case "content" -> settings.getEnableContent() == null || settings.getEnableContent() == 1;
            default -> true;
        };
    }
}
