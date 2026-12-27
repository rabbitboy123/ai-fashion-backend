package com.fashion.backend.modules.order.dto.request;

import com.fashion.backend.common.constant.OrderStatus;

import java.util.List;

public enum AdminOrderGroup {
    ALL(List.of()),
    IN_PROGRESS(List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED,
            OrderStatus.SHIPPING, OrderStatus.REFUND_REQUIRED)),
    DELIVERED(List.of(OrderStatus.DELIVERED)),
    CANCELLED(List.of(OrderStatus.CANCELLED));

    private final List<OrderStatus> statuses;

    AdminOrderGroup(List<OrderStatus> statuses) {
        this.statuses = statuses;
    }

    public List<OrderStatus> statuses() {
        return statuses;
    }
}
