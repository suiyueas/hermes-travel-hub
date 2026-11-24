package com.touristattraction.system.utils;

import com.touristattraction.system.domain.AdminLoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 管理端安全工具类 — 获取当前登录管理员信息
 */
public class AdminSecurityUtil {

    private AdminSecurityUtil() {}

    /**
     * 获取当前登录管理员
     */
    public static AdminLoginUser getCurrentAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AdminLoginUser adminUser) {
            return adminUser;
        }
        return null;
    }

    /**
     * 获取当前管理员 ID
     */
    public static Long getCurrentAdminId() {
        AdminLoginUser admin = getCurrentAdmin();
        return admin != null ? admin.getId() : null;
    }
}