package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.AdminUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 管理员 Mapper — 对应 admin_users 表
 */
@Mapper
public interface AdminUserMapper {

    AdminUser findById(@Param("id") Long id);

    AdminUser findByUsername(@Param("username") String username);

    int countAll();

    int insert(AdminUser adminUser);

    int update(AdminUser adminUser);

    int updateLastLogin(@Param("id") Long id, @Param("lastLoginAt") LocalDateTime lastLoginAt, @Param("lastLoginIp") String lastLoginIp);
}