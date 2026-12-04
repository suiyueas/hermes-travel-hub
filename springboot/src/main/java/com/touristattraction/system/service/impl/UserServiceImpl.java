package com.touristattraction.system.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.dto.RegisterDTO;
import com.touristattraction.system.domain.dto.UpdateProfileDTO;
import com.touristattraction.system.domain.vo.UserVO;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.mapper.UserMapper;
import com.touristattraction.system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public UserVO register(RegisterDTO dto) {
        if (userMapper.findByUsername(dto.getUsername()) != null) {
            throw new BusinessException(400, "用户名已存在");
        }
        if (dto.getEmail() != null && userMapper.findByEmail(dto.getEmail()) != null) {
            throw new BusinessException(400, "邮箱已被注册");
        }
        if (dto.getPhone() != null && userMapper.findByPhone(dto.getPhone()) != null) {
            throw new BusinessException(400, "手机号已被注册");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setRole("USER");
        user.setMemberLevel(0);
        user.setMemberPoints(0);
        user.setMemberLevelId(1); // 默认普通会员

        userMapper.insert(user);
        return toVO(user);
    }

    @Override
    public UserVO getUserById(Long id) {
        User user = userMapper.findById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    public User findByUsername(String username) {
        return userMapper.findByUsername(username);
    }

    @Override
    @Transactional
    public UserVO updateProfile(Long userId, UpdateProfileDTO dto) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        // 用户名修改（检查重复）
        if (dto.getUsername() != null && !dto.getUsername().equals(user.getUsername())) {
            if (userMapper.findByUsername(dto.getUsername()) != null) {
                throw new BusinessException(400, "用户名已存在");
            }
            user.setUsername(dto.getUsername());
        }
        if (dto.getEmail() != null) user.setEmail(dto.getEmail());
        if (dto.getPhone() != null) user.setPhone(dto.getPhone());
        if (dto.getPreferences() != null) {
            // 确保preferences是有效的JSON格式
            String prefs = dto.getPreferences().trim();
            if (!prefs.startsWith("[") && !prefs.startsWith("{")) {
                // 如果不是JSON格式，将其转换为JSON数组
                try {
                    String[] items = prefs.split("[,，、\\s]+");
                    prefs = objectMapper.writeValueAsString(items);
                } catch (JsonProcessingException e) {
                    // 保持原样
                }
            }
            user.setPreferences(prefs);
        }
        if (dto.getPersonalizationEnabled() != null) user.setPersonalizationEnabled(dto.getPersonalizationEnabled());
        if (dto.getAiRetentionDays() != null) {
            int days = Math.max(1, Math.min(dto.getAiRetentionDays(), 365));
            user.setAiRetentionDays(days);
        }
        if (dto.getAvatar() != null) {
            String avatar = dto.getAvatar().trim();
            boolean safe = avatar.startsWith("/files/")
                    || avatar.toLowerCase().startsWith("https://")
                    || avatar.toLowerCase().startsWith("http://");
            if (!safe) {
                throw new BusinessException(400, "头像地址不合法");
            }
            if (avatar.length() > 500) {
                throw new BusinessException(400, "头像地址过长");
            }
            user.setAvatar(avatar);
        }

        userMapper.update(user);
        return toVO(user);
    }

    @Override
    public PageResult<UserVO> listUsers(int pageNum, int pageSize, String keyword) {
        if (pageNum < 1) pageNum = 1;
        if (pageSize < 1) pageSize = 20;
        String kw = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();
        int offset = (pageNum - 1) * pageSize;
        long total = userMapper.countWithKeyword(kw);
        List<UserVO> rows = userMapper.findPage(kw, offset, pageSize)
                .stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(total, rows, pageNum, pageSize);
    }

    @Override
    @Transactional
    public void updateUserStatus(Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态值非法，仅支持 0(禁用)/1(正常)");
        }
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if ("ADMIN".equals(user.getRole()) && status == 0) {
            throw new BusinessException(400, "不能禁用管理员账号");
        }
        user.setStatus(status);
        userMapper.update(user);
    }

    @Override
    @Transactional
    public void upgradeMemberLevel(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (user.getMemberLevel() != null && user.getMemberLevel() >= 1) {
            throw new BusinessException(400, "您已是 VIP 会员");
        }
        user.setMemberLevel(1);
        userMapper.update(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(400, "当前密码错误");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException(400, "新密码至少 6 位");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userMapper.update(user);
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }
}