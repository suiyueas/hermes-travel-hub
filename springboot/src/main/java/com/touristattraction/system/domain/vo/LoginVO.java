package com.touristattraction.system.domain.vo;

import lombok.Data;

/**
 * 登录响应
 */
@Data
public class LoginVO {

    private Long userId;
    private String username;
    private String role;
    private String accessToken;
    private String refreshToken;
}
