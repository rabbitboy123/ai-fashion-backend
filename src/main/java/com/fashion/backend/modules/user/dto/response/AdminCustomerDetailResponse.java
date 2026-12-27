package com.fashion.backend.modules.user.dto.response;

import com.fashion.backend.modules.order.dto.response.OrderResponse;

import java.time.LocalDateTime;
import com.fashion.backend.modules.user.entity.CustomerStatus;
import java.util.List;

public record AdminCustomerDetailResponse(
        Long id,
        String fullName,
        String email,
        CustomerStatus status,
        LocalDateTime createdAt,
        List<OrderResponse> orders
) {
}
