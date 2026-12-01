package com.touristattraction.system.domain;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 用户通知设置实体 — 对应 user_notification_settings 表
 */
@Data
public class UserNotificationSetting {

    private Long id;
    private Long userId;              // 用户ID
    
    // 按类型开关
    private Integer enableOrder;      // 订单通知
    private Integer enableMember;     // 会员通知
    private Integer enableSystem;     // 系统通知
    private Integer enableInteract;   // 互动通知
    private Integer enableOperate;    // 运营通知（默认关闭）
    private Integer enableAi;         // AI通知
    private Integer enableAudit;      // 审核结果通知（游记/评价/评论审核）
    private Integer enableSecurity;   // 安全提醒通知
    private Integer enableContent;    // 内容动态通知（关注的人发布等）

    // 通知方式
    private Integer enableDesktop;    // 桌面通知开关
    private Integer enableEmail;      // 邮件通知开关
    
    // 免打扰设置
    private LocalTime quietHoursStart; // 免打扰开始时间
    private LocalTime quietHoursEnd;   // 免打扰结束时间
    private Integer enableQuietHours;  // 是否启用免打扰
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
