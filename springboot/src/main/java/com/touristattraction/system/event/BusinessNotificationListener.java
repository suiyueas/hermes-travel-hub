package com.touristattraction.system.event;

import com.touristattraction.system.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 业务事件通知监听器。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BusinessNotificationListener {

    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(NotificationEvent event) {
        try {
            notificationService.sendNotification(
                    event.getUserId(),
                    event.getType(),
                    event.getTitle(),
                    event.getContent(),
                    event.getJumpUrl(),
                    event.getJumpTarget(),
                    event.getSourceId(),
                    event.getSourceType()
            );
        } catch (Exception e) {
            // 通知失败不能影响已经提交的业务
            log.error("业务通知发送失败, userId={}, title={}", event.getUserId(), event.getTitle(), e);
        }
    }
}
