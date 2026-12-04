package com.touristattraction.system.service.impl;

import com.touristattraction.system.domain.LoginUser;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security 用户详情服务
 * AuthenticationManager.authenticate() 会调用 loadUserByUsername 加载用户
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户名或密码错误");
        }
        // 被管理员禁用的账号不允许登录（status 为 null 视为正常，兼容迁移前的数据）
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new DisabledException("账号已被禁用，请联系管理员");
        }

        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setPasswordHash(user.getPasswordHash());
        loginUser.setRole(user.getRole());
        loginUser.setMemberLevel(user.getMemberLevel());
        return loginUser;
    }
}