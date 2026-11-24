package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 预算分配请求
 */
@Data
public class BudgetDTO {

    @NotNull(message = "总预算不能为空")
    private BigDecimal totalBudget;

    @NotNull(message = "出行天数不能为空")
    private Integer days;

    private Integer peopleCount;
    private String preferences;  // 偏好，如"吃得好""住宿干净就行"
}
