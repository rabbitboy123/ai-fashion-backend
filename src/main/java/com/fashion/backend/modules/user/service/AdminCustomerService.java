package com.fashion.backend.modules.user.service;

import com.fashion.backend.common.api.PageResponse;
import com.fashion.backend.common.constant.RoleType;
import com.fashion.backend.common.exception.ResourceNotFoundException;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.order.service.OrderService;
import com.fashion.backend.modules.user.dto.response.AdminCustomerDetailResponse;
import com.fashion.backend.modules.user.dto.response.AdminCustomerSummaryResponse;
import com.fashion.backend.modules.user.entity.User;
import com.fashion.backend.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminCustomerService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    public PageResponse<AdminCustomerSummaryResponse> search(String query, int page, int size) {
        String normalizedQuery = query == null ? "" : query.trim();
        Page<User> users = userRepository.searchByRole(
                RoleType.ROLE_CUSTOMER,
                normalizedQuery,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));

        List<Long> ids = users.getContent().stream().map(User::getId).toList();
        Map<Long, Long> counts = ids.isEmpty() ? Map.of() : orderRepository.countOrdersByCustomerIds(ids)
                .stream().collect(Collectors.toMap(OrderRepository.CustomerOrderCount::getUserId,
                        OrderRepository.CustomerOrderCount::getOrderCount));
        Page<AdminCustomerSummaryResponse> result = users.map(user -> new AdminCustomerSummaryResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getStatus(), user.getCreatedAt(),
                counts.getOrDefault(user.getId(), 0L)));
        return PageResponse.from(result);
    }

    public AdminCustomerDetailResponse getById(Long id) {
        User user = userRepository.findById(id)
                .filter(candidate -> candidate.getRole() == RoleType.ROLE_CUSTOMER)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng với ID: " + id));
        return new AdminCustomerDetailResponse(user.getId(), user.getFullName(), user.getEmail(), user.getStatus(),
                user.getCreatedAt(), orderService.getUserOrders(id));
    }
}
