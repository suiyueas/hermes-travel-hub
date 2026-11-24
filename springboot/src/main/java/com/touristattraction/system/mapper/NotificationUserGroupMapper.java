package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.NotificationUserGroup;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface NotificationUserGroupMapper {
    List<NotificationUserGroup> findAll();
    NotificationUserGroup findById(Long id);
    int insert(NotificationUserGroup group);
    int update(NotificationUserGroup group);
    int deleteById(Long id);
}
