package com.fashion.backend.modules.user.dto.response;

import java.time.LocalDateTime;

public record AdminCustomerSummaryResponse(
        Long id,
        String fullName,
        String email,
        LocalDateTime createdAt,
        long orderCount
) {
}
