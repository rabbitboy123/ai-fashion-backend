package com.fashion.backend.modules.user.controller;

import com.fashion.backend.common.api.ApiResponse;
import com.fashion.backend.common.api.PageResponse;
import com.fashion.backend.modules.user.dto.response.AdminCustomerDetailResponse;
import com.fashion.backend.modules.user.dto.response.AdminCustomerSummaryResponse;
import com.fashion.backend.modules.user.service.AdminCustomerService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/customers")
@PreAuthorize("hasRole('ADMIN')")
@Validated
@RequiredArgsConstructor
public class AdminCustomerController {

    private final AdminCustomerService customerService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminCustomerSummaryResponse>>> search(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ResponseEntity.ok(ApiResponse.success(customerService.search(query, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminCustomerDetailResponse>> getById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(ApiResponse.success(customerService.getById(id)));
    }
}
