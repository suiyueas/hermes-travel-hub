package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 模拟下单请求
 */
@Data
public class OrderCreateDTO {

    @NotBlank(message = "产品名称不能为空")
    private String productName;

    @NotNull(message = "订单金额不能为空")
    @Positive(message = "订单金额必须大于 0")
    private BigDecimal amount;

    /** ticket / hotel / restaurant / subscription，默认 ticket */
    private String orderType = "ticket";

    private Long merchantId;

    /** 可选支付方式，下单时不写入，支付时写入 */
    private String paymentMethod;
}
