package com.fashion.backend.modules.order.controller;

import com.fashion.backend.common.api.ApiResponse;
import com.fashion.backend.modules.order.dto.request.AdminOrderGroup;
import com.fashion.backend.modules.order.dto.request.UpdateOrderStatusRequest;
import com.fashion.backend.modules.order.dto.request.ConfirmManualRefundRequest;
import com.fashion.backend.modules.order.dto.response.OrderResponse;
import com.fashion.backend.modules.order.dto.response.AdminOrderPageResponse;
import com.fashion.backend.modules.order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getAllOrders() {
        List<OrderResponse> response = orderService.getAllOrders();
        return ResponseEntity.ok(ApiResponse.success("Lấy toàn bộ đơn hàng thành công", response));
    }

    @GetMapping("/page")
    public ApiResponse<AdminOrderPageResponse> getOrderPage(
            @RequestParam(defaultValue = "0") @Min(0) @Max(Integer.MAX_VALUE / 5) int page,
            @RequestParam(defaultValue = "ALL") AdminOrderGroup group) {
        return ApiResponse.success(orderService.getAdminOrderPage(page, group));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable @Positive Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        OrderResponse response = orderService.updateOrderStatus(id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái đơn hàng thành công", response));
    }
    @PostMapping("/{id}/confirm-refund")
    public ResponseEntity<ApiResponse<OrderResponse>> confirmManualRefund(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ConfirmManualRefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success(orderService.confirmManualRefund(id, request.refundReference())));
    }
}
