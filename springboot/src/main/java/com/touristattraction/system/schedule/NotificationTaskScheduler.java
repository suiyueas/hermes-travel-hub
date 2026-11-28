package com.touristattraction.system.schedule;

import com.touristattraction.system.domain.NotificationTask;
import com.touristattraction.system.mapper.NotificationTaskMapper;
import com.touristattraction.system.service.NotificationAdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时发布通知任务：扫描已到发送时间的待发送任务并执行。
 * 通过代理调用 adminService.executeTask，保证事务注解生效。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationTaskScheduler {

    private final NotificationTaskMapper taskMapper;
    private final NotificationAdminService adminService;

    @Scheduled(initialDelay = 10000, fixedDelay = 60000)
    public void sendDueTasks() {
        List<NotificationTask> tasks;
        try {
            tasks = taskMapper.findPending(LocalDateTime.now());
        } catch (Exception e) {
            log.error("查询待发送通知任务失败", e);
            return;
        }

        for (NotificationTask task : tasks) {
            try {
                adminService.executeTask(task.getId());
                log.info("定时通知任务{}已发送", task.getId());
            } catch (Exception e) {
                log.error("定时通知任务{}发送失败", task.getId(), e);
            }
        }
    }
}
