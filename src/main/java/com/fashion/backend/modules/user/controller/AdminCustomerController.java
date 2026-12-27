package com.fashion.backend.modules.user.controller;

import com.fashion.backend.common.api.ApiResponse;
import com.fashion.backend.common.api.PageResponse;
import com.fashion.backend.modules.user.dto.response.AdminCustomerDetailResponse;
import com.fashion.backend.modules.user.dto.response.AdminCustomerSummaryResponse;
import com.fashion.backend.modules.user.service.AdminCustomerService;
import com.fashion.backend.modules.user.service.AdminCustomerManagementService;
import com.fashion.backend.modules.user.entity.CustomerStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    private final AdminCustomerManagementService management;

    public record EditCustomerRequest(@NotBlank @Size(max = 100) String fullName) {}
    public record StatusRequest(@NotNull CustomerStatus status) {}
    public record CreateCustomerRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 100) String fullName
    ) {}

    @PostMapping
    public ResponseEntity<ApiResponse<AdminCustomerDetailResponse>> create(
            @Valid @RequestBody CreateCustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(management.create(request.email(), request.fullName())));
    }

    @PatchMapping("/{id}")
    public ApiResponse<AdminCustomerDetailResponse> update(@PathVariable @Positive Long id,
            @Valid @RequestBody EditCustomerRequest request) {
        return ApiResponse.success(management.updateName(id, request.fullName()));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<AdminCustomerDetailResponse> changeStatus(@PathVariable @Positive Long id,
            @Valid @RequestBody StatusRequest request) {
        return ApiResponse.success(management.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        management.delete(id);
        return ResponseEntity.noContent().build();
    }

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
