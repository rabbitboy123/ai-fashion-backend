package com.fashion.backend.modules.order.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmManualRefundRequest(
        @NotBlank @Size(max = 100) String refundReference
) {}
