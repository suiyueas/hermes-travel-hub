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
}
