package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.UserNotificationSetting;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户通知设置Mapper接口
 */
@Mapper
public interface UserNotificationSettingMapper {

    /**
     * 插入通知设置
     */
    int insert(UserNotificationSetting setting);

    /**
     * 根据用户ID查询通知设置
     */
    UserNotificationSetting findByUserId(Long userId);

    /**
     * 更新通知设置
     */
    int update(UserNotificationSetting setting);

    /**
     * 删除通知设置
     */
    int deleteByUserId(Long userId);
}
