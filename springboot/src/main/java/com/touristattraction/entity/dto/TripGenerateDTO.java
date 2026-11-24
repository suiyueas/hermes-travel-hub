package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 行程生成请求
 */
@Data
public class TripGenerateDTO {

    private List<Long> spotIds;  // 可选，为空时由 AI 推荐

    @NotNull(message = "出行天数不能为空")
    private Integer days;

    private BigDecimal totalBudget;
    private Integer peopleCount;
    private LocalDate startDate;  // 出发日期
    private String preferences;   // 偏好描述
    private String style;          // 行程风格: compact(紧凑) / relaxed(悠闲)
}
