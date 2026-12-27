package com.fashion.backend.modules.order.service;

import com.fashion.backend.common.constant.OrderStatus;
import com.fashion.backend.modules.order.dto.request.AdminOrderGroup;
import com.fashion.backend.modules.order.dto.request.CreateOrderRequest;
import com.fashion.backend.modules.order.dto.response.OrderResponse;
import com.fashion.backend.modules.order.dto.response.AdminOrderPageResponse;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(Long userId, CreateOrderRequest request);
    List<OrderResponse> getUserOrders(Long userId);
    OrderResponse getOrderById(Long userId, Long orderId, boolean isAdmin);
    List<OrderResponse> getAllOrders();
    AdminOrderPageResponse getAdminOrderPage(int page, AdminOrderGroup group);
    OrderResponse updateOrderStatus(Long orderId, OrderStatus status);
    OrderResponse confirmManualRefund(Long orderId, String refundReference);
}
