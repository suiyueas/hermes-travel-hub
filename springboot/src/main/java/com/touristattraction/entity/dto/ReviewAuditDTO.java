package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 审核评价请求
 */
@Data
public class ReviewAuditDTO {

    @NotNull(message = "审核状态不能为空")
    private Integer status;  // 1通过 2驳回

    private String rejectReason;  // 驳回理由（驳回时必填）
}
