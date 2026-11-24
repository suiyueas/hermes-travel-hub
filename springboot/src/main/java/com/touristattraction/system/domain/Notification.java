package com.touristattraction.system.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知实体 — 对应 notifications 表
 */
@Data
public class Notification {

    private Long id;
    private Long userId;             // 接收用户ID
    private String notificationType; // 类型: order/member/system/interact/operate/ai
    private String priority;         // 优先级: P0/P1/P2
    private String title;            // 通知标题
    private String content;          // 通知内容
    private String jumpUrl;          // 跳转链接
    private String jumpTarget;       // 跳转方式: _self/_blank
    private Integer showDesktop;     // 是否显示桌面通知: 0-不显示 1-显示
    private Integer isRead;          // 是否已读: 0-未读 1-已读
    private Integer isHandled;       // 是否已处理: 0-未处理 1-已处理
    private LocalDateTime readAt;    // 阅读时间
    private String sourceId;         // 来源业务ID
    private String sourceType;       // 来源业务类型
    private Integer isActive;        // 是否有效
    private LocalDateTime createdAt; // 发送时间
}
