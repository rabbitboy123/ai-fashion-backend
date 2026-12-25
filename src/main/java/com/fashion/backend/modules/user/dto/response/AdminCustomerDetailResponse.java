package com.fashion.backend.modules.user.dto.response;

import com.fashion.backend.modules.order.dto.response.OrderResponse;

import java.time.LocalDateTime;
import java.util.List;

public record AdminCustomerDetailResponse(
        Long id,
        String fullName,
        String email,
        LocalDateTime createdAt,
        List<OrderResponse> orders
) {
}
