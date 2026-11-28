package com.touristattraction.controller;

import com.touristattraction.entity.Order;
import com.touristattraction.service.OrderService;
import com.touristattraction.system.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端订单核销接口（paid -> completed）
 */
@Tag(name = "管理端订单", description = "订单核销")
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @Operation(summary = "核销已支付订单")
    @PostMapping("/{id}/complete")
    public Result<Order> complete(@PathVariable Long id) {
        return Result.success(orderService.completeOrder(id));
    }
}
