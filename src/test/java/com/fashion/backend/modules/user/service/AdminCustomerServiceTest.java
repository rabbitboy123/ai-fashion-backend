package com.fashion.backend.modules.user.service;

import com.fashion.backend.common.constant.RoleType;
import com.fashion.backend.common.exception.ResourceNotFoundException;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.order.service.OrderService;
import com.fashion.backend.modules.user.entity.User;
import com.fashion.backend.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCustomerServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderService orderService;

    @Test
    void listsOnlyCustomerFieldsWithOrderCounts() {
        AdminCustomerService service = new AdminCustomerService(userRepository, orderRepository, orderService);
        User customer = User.builder().id(7L).fullName("Nguyễn A")
                .email("a@example.test").password("encoded-secret").role(RoleType.ROLE_CUSTOMER).build();
        when(userRepository.searchByRole(eq(RoleType.ROLE_CUSTOMER), eq("a"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(customer)));
        OrderRepository.CustomerOrderCount count = new OrderRepository.CustomerOrderCount() {
            public Long getUserId() { return 7L; }
            public long getOrderCount() { return 2L; }
        };
        when(orderRepository.countOrdersByCustomerIds(List.of(7L))).thenReturn(List.of(count));

        var response = service.search(" a ", 0, 20);

        assertEquals(1, response.getTotalElements());
        assertEquals(2, response.getContent().get(0).orderCount());
        assertEquals("a@example.test", response.getContent().get(0).email());
        verify(userRepository).searchByRole(eq(RoleType.ROLE_CUSTOMER), eq("a"), any(Pageable.class));
    }

    @Test
    void rejectsAdminAsCustomerDetail() {
        AdminCustomerService service = new AdminCustomerService(userRepository, orderRepository, orderService);
        User admin = User.builder().id(1L).role(RoleType.ROLE_ADMIN).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(ResourceNotFoundException.class, () -> service.getById(1L));
    }

    @Test
    void detailIncludesOnlyThatCustomersOrders() {
        AdminCustomerService service = new AdminCustomerService(userRepository, orderRepository, orderService);
        User customer = User.builder().id(7L).email("a@example.test")
                .fullName("Nguyễn A").role(RoleType.ROLE_CUSTOMER).build();
        when(userRepository.findById(7L)).thenReturn(Optional.of(customer));
        when(orderService.getUserOrders(7L)).thenReturn(List.of());

        var response = service.getById(7L);

        assertEquals(7L, response.id());
        assertEquals(List.of(), response.orders());
        verify(orderService).getUserOrders(7L);
    }
}
