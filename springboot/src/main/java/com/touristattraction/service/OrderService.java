package com.touristattraction.service;

import com.touristattraction.entity.Order;
import com.touristattraction.entity.dto.OrderCreateDTO;
import com.touristattraction.system.domain.PageResult;

/**
 * 轻量订单服务（模拟交易闭环，不涉及真实支付）
 */
public interface OrderService {

    /** 下单：pending */
    Order createOrder(Long userId, OrderCreateDTO dto);

    /** 我的订单（分页） */
    PageResult<Order> listOrders(Long userId, Integer pageNum, Integer pageSize);

    /** 订单详情（校验归属） */
    Order getOrder(Long userId, Long id);

    /** 按订单号查询（校验归属） */
    Order getByOrderNo(Long userId, String orderNo);

    /** 取消订单：仅 pending 可取消 */
    Order cancelOrder(Long userId, Long id);

    /** 模拟支付回调：pending -> paid */
    Order mockPay(Long userId, String orderNo);

    /** 核销：paid -> completed（管理端调用） */
    Order completeOrder(Long id);
}
