package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.NotificationTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface NotificationTaskMapper {
    int insert(NotificationTask task);
    NotificationTask findById(Long id);
    List<NotificationTask> findAll(@Param("offset") int offset, @Param("limit") int limit,
                                   @Param("status") Integer status, @Param("type") String type,
                                   @Param("keyword") String keyword);
    int count(@Param("status") Integer status, @Param("type") String type, @Param("keyword") String keyword);
    List<NotificationTask> findPending(@Param("now") LocalDateTime now);
    int update(NotificationTask task);
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
    int updateTargetCount(@Param("id") Long id, @Param("count") int count);
    int incrementSentCount(@Param("id") Long id, @Param("count") int count);
    int incrementReadCount(@Param("id") Long id);
}
