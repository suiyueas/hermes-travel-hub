package com.touristattraction.system.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息响应（脱敏）
 */
@Data
public class UserVO {

    private Long id;
    private String username;
    private String email;
    private String phone;
    private String role;
    private Integer memberLevel;
    private String preferences;
    private Boolean personalizationEnabled;
    private Integer aiRetentionDays;
    private String avatar;
    private LocalDateTime createdAt;
}
