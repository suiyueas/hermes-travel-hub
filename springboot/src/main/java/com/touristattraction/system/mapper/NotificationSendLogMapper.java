package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.NotificationSendLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface NotificationSendLogMapper {
    int batchInsert(@Param("logs") List<NotificationSendLog> logs);
    List<NotificationSendLog> findByTaskId(@Param("taskId") Long taskId, @Param("offset") int offset, @Param("limit") int limit);
    int countByTaskId(Long taskId);
}
