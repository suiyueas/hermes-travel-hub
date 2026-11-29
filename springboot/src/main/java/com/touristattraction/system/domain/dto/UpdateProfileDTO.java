package com.touristattraction.system.domain.dto;

import lombok.Data;

/**
 * 更新个人信息请求
 */
@Data
public class UpdateProfileDTO {

    private String username;
    private String email;
    private String phone;
    private String preferences; // 偏好 JSON
    private Boolean personalizationEnabled; // 个性化推荐开关
    private Integer aiRetentionDays;        // AI 会话保留天数（1-365）
    private String avatar;                  // 头像URL（上传接口返回）
}
