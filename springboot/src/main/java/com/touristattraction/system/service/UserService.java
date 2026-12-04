package com.touristattraction.system.service;

import com.touristattraction.system.domain.User;
import com.touristattraction.system.domain.dto.RegisterDTO;
import com.touristattraction.system.domain.dto.UpdateProfileDTO;
import com.touristattraction.system.domain.vo.UserVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 注册
     */
    UserVO register(RegisterDTO dto);

    /**
     * 根据 ID 查询
     */
    UserVO getUserById(Long id);

    /**
     * 根据用户名查询（内部使用，含密码）
     */
    User findByUsername(String username);

    /**
     * 更新个人信息
     */
    UserVO updateProfile(Long userId, UpdateProfileDTO dto);

    /**
     * 获取用户列表（管理端，分页 + 关键字搜索）
     */
    PageResult<UserVO> listUsers(int pageNum, int pageSize, String keyword);

    /**
     * 禁用/启用用户
     */
    void updateUserStatus(Long userId, Integer status);

    /**
     * 升级会员等级
     */
    void upgradeMemberLevel(Long userId);

    /**
     * 修改密码
     */
    void changePassword(Long userId, String oldPassword, String newPassword);
}