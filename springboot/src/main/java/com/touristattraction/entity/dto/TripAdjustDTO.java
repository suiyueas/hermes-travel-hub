package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 行程微调请求
 */
@Data
public class TripAdjustDTO {

    @NotBlank(message = "修改指令不能为空")
    private String instruction;  // 自然语言修改意图
}
