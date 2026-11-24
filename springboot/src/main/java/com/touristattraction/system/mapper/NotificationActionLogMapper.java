package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.NotificationActionLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通知操作日志Mapper
 */
@Mapper
public interface NotificationActionLogMapper {

    int insert(NotificationActionLog log);

    List<NotificationActionLog> findByNotificationId(@Param("notificationId") Long notificationId);

    List<NotificationActionLog> findByUserId(@Param("userId") Long userId,
                                              @Param("offset") int offset,
                                              @Param("limit") int limit);
}
