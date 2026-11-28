package com.touristattraction.service.impl;

import com.touristattraction.entity.Order;
import com.touristattraction.entity.dto.OrderCreateDTO;
import com.touristattraction.mapper.OrderMapper;
import com.touristattraction.service.OrderService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 订单服务实现。
 * 状态机：pending -> paid -> completed；pending -> cancelled。非法流转直接拒绝。
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    @Transactional
    public Order createOrder(Long userId, OrderCreateDTO dto) {
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        String type = dto.getOrderType() == null || dto.getOrderType().isBlank()
                ? "ticket" : dto.getOrderType();

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setMerchantId(dto.getMerchantId());
        order.setOrderType(type);
        order.setProductName(dto.getProductName());
        order.setAmount(dto.getAmount());
        // 演示佣金按 5% 估算
        order.setCommissionAmount(dto.getAmount().multiply(new BigDecimal("0.05"))
                .setScale(2, RoundingMode.HALF_UP));
        order.setStatus("pending");
        orderMapper.insert(order);
        return orderMapper.findById(order.getId());
    }

    @Override
    public PageResult<Order> listOrders(Long userId, Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 || pageSize > 100 ? 20 : pageSize;
        long total = orderMapper.countByUserId(userId);
        List<Order> rows = orderMapper.findByUserId(userId, (page - 1) * size, size);
        return new PageResult<>(total, rows, page, size);
    }

    @Override
    public Order getOrder(Long userId, Long id) {
        Order order = orderMapper.findById(id);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (userId == null || !Objects.equals(order.getUserId(), userId)) {
            throw new BusinessException(403, "无权查看该订单");
        }
        return order;
    }

    @Override
    public Order getByOrderNo(Long userId, String orderNo) {
        Order order = orderMapper.findByOrderNo(orderNo);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (userId == null || !Objects.equals(order.getUserId(), userId)) {
            throw new BusinessException(403, "无权查看该订单");
        }
        return order;
    }

    @Override
    @Transactional
    public Order cancelOrder(Long userId, Long id) {
        Order order = getOrder(userId, id);
        if (!"pending".equals(order.getStatus())) {
            throw new BusinessException(400, "当前订单状态不允许取消");
        }
        orderMapper.updateStatus(id, "cancelled");
        return orderMapper.findById(id);
    }

    @Override
    @Transactional
    public Order mockPay(Long userId, String orderNo) {
        Order order = orderMapper.findByOrderNo(orderNo);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (userId == null || !Objects.equals(order.getUserId(), userId)) {
            throw new BusinessException(403, "无权支付该订单");
        }
        if (!"pending".equals(order.getStatus())) {
            throw new BusinessException(400, "订单不是待支付状态");
        }
        String paymentId = "MOCK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        orderMapper.markPaid(order.getId(), "mock", paymentId);
        return orderMapper.findById(order.getId());
    }

    @Override
    @Transactional
    public Order completeOrder(Long id) {
        Order order = orderMapper.findById(id);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!"paid".equals(order.getStatus())) {
            throw new BusinessException(400, "只有已支付订单可以核销");
        }
        orderMapper.markCompleted(id);
        return orderMapper.findById(id);
    }

    private String generateOrderNo() {
        return "TA" + LocalDateTime.now().format(ORDER_NO_FMT)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}
