package com.touristattraction.controller;

import com.touristattraction.entity.Order;
import com.touristattraction.entity.dto.OrderCreateDTO;
import com.touristattraction.service.OrderService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户端订单接口（模拟下单/支付/取消）
 */
@Tag(name = "订单", description = "模拟交易闭环")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "创建订单")
    @PostMapping
    public Result<Order> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.success(orderService.createOrder(SecurityUtil.getCurrentUserId(), dto));
    }

    @Operation(summary = "我的订单")
    @GetMapping
    public Result<PageResult<Order>> list(@RequestParam(defaultValue = "1") Integer pageNum,
                                          @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.success(orderService.listOrders(SecurityUtil.getCurrentUserId(), pageNum, pageSize));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<Order> detail(@PathVariable Long id) {
        return Result.success(orderService.getOrder(SecurityUtil.getCurrentUserId(), id));
    }

    @Operation(summary = "按订单号查询订单")
    @GetMapping("/no/{orderNo}")
    public Result<Order> detailByNo(@PathVariable String orderNo) {
        return Result.success(orderService.getByOrderNo(SecurityUtil.getCurrentUserId(), orderNo));
    }

    @Operation(summary = "取消订单（仅待支付）")
    @PostMapping("/{id}/cancel")
    public Result<Order> cancel(@PathVariable Long id) {
        return Result.success(orderService.cancelOrder(SecurityUtil.getCurrentUserId(), id));
    }

    @Operation(summary = "模拟支付回调（pending -> paid）")
    @PostMapping("/{orderNo}/pay")
    public Result<Order> mockPay(@PathVariable String orderNo) {
        return Result.success(orderService.mockPay(SecurityUtil.getCurrentUserId(), orderNo));
    }
}
