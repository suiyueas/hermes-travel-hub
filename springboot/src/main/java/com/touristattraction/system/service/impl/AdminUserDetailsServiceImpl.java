package com.touristattraction.system.service.impl;

import com.touristattraction.system.domain.AdminLoginUser;
import com.touristattraction.system.domain.AdminUser;
import com.touristattraction.system.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security 管理员详情服务
 */
@Service
@RequiredArgsConstructor
public class AdminUserDetailsServiceImpl implements UserDetailsService {

    private final AdminUserMapper adminUserMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AdminUser adminUser = adminUserMapper.findByUsername(username);
        if (adminUser == null) {
            throw new UsernameNotFoundException("管理员账号不存在");
        }

        AdminLoginUser loginUser = new AdminLoginUser();
        loginUser.setId(adminUser.getId());
        loginUser.setUsername(adminUser.getUsername());
        loginUser.setPasswordHash(adminUser.getPasswordHash());
        loginUser.setDisplayName(adminUser.getDisplayName());
        loginUser.setAvatar(adminUser.getAvatar());
        loginUser.setIsActive(adminUser.getIsActive());
        return loginUser;
    }
}