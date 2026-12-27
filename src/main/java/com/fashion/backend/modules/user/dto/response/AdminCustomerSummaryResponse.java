package com.fashion.backend.modules.user.dto.response;

import java.time.LocalDateTime;
import com.fashion.backend.modules.user.entity.CustomerStatus;

public record AdminCustomerSummaryResponse(
        Long id,
        String fullName,
        String email,
        CustomerStatus status,
        LocalDateTime createdAt,
        long orderCount
) {
}
