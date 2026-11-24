package com.touristattraction.system.domain.vo;

import lombok.Data;

/**
 * 管理员登录响应
 */
@Data
public class AdminLoginVO {

    private Long adminId;
    private String username;
    private String displayName;
    private String avatar;
    private String accessToken;
    private String refreshToken;
}