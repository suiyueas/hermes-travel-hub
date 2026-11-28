package com.touristattraction.system.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 业务事件产生的站内通知。
 * 由业务服务在事务内发布，监听器在事务提交后异步落库，
 * 避免通知失败影响主业务流程。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEvent {

    private Long userId;
    private String type;
    private String title;
    private String content;
    private String jumpUrl;
    private String jumpTarget;
    private String sourceId;
    private String sourceType;
}
