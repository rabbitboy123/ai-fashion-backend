package com.fashion.backend.modules.order.dto.response;

import com.fashion.backend.common.api.PageResponse;

import java.math.BigDecimal;

public record AdminOrderPageResponse(
        PageResponse<OrderResponse> orders,
        long totalOrderCount,
        BigDecimal totalOrderValue
) {}
