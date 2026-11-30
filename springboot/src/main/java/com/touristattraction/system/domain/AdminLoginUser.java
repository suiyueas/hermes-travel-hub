package com.touristattraction.system.domain;

import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security 管理员登录主体
 */
@Data
public class AdminLoginUser implements UserDetails {

    private Long id;
    private String username;
    private String passwordHash;
    private String displayName;
    private String avatar;
    private Boolean isActive;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        // 只有显式置 0 才视为禁用；历史数据/迁移导致 is_active 为 NULL 时按启用处理，
        // 避免登录误判为 DisabledException(403)
        return isActive == null || isActive;
    }
}