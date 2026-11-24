package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.Notification;
import com.touristattraction.system.domain.vo.AdminNotificationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 通知Mapper接口
 */
@Mapper
public interface NotificationMapper {

    /**
     * 插入通知
     */
    int insert(Notification notification);

    /**
     * 根据ID查询通知
     */
    Notification findById(Long id);

    /**
     * 查询用户的通知列表
     */
    List<Notification> findByUserId(@Param("userId") Long userId, 
                                    @Param("offset") int offset, 
                                    @Param("limit") int limit);

    /**
     * 查询用户的通知列表（按类型筛选）
     */
    List<Notification> findByUserIdAndType(@Param("userId") Long userId, 
                                           @Param("notificationType") String notificationType,
                                           @Param("offset") int offset, 
                                           @Param("limit") int limit);

    /**
     * 查询用户的未读通知列表
     */
    List<Notification> findUnreadByUserId(@Param("userId") Long userId, 
                                          @Param("offset") int offset, 
                                          @Param("limit") int limit);

    /**
     * 统计用户的通知总数
     */
    int countByUserId(Long userId);

    /**
     * 统计用户的未读通知数
     */
    int countUnreadByUserId(Long userId);

    /**
     * 统计用户指定类型的未读通知数
     */
    int countUnreadByUserIdAndType(@Param("userId") Long userId, 
                                   @Param("notificationType") String notificationType);

    /**
     * 标记通知为已读
     */
    int markAsRead(Long id);

    /**
     * 标记用户所有通知为已读
     */
    int markAllAsRead(Long userId);

    /**
     * 删除通知（逻辑删除）
     */
    int deleteById(Long id);

    /**
     * 更新通知
     */
    int update(Notification notification);

    // ============ 管理员用户通知查询 ============

    /**
     * 管理员查询用户通知列表（含用户信息和任务信息）
     */
    List<AdminNotificationVO> findForAdmin(@Param("userId") Long userId,
                                           @Param("status") String status,
                                           @Param("notificationType") String notificationType,
                                           @Param("startDate") String startDate,
                                           @Param("endDate") String endDate,
                                           @Param("userIds") List<Long> userIds,
                                           @Param("offset") int offset,
                                           @Param("limit") int limit);

    /**
     * 管理员统计用户通知数量
     */
    int countForAdmin(@Param("userId") Long userId,
                      @Param("status") String status,
                      @Param("notificationType") String notificationType,
                      @Param("startDate") String startDate,
                      @Param("endDate") String endDate,
                      @Param("userIds") List<Long> userIds);

    /**
     * 统计用户通知各状态数量
     */
    Map<String, Object> countGroupByStatus(@Param("userId") Long userId);

    /**
     * 管理员标记通知为已读（不校验userId）
     */
    int adminMarkAsRead(@Param("id") Long id);

    /**
     * 恢复已删除的通知
     */
    int restoreById(@Param("id") Long id);

    /**
     * 管理员物理删除通知
     */
    int adminDeleteById(@Param("id") Long id);
}
