package com.fashion.backend.modules.order.service;

import com.fashion.backend.common.constant.OrderStatus;
import com.fashion.backend.modules.order.dto.request.AdminOrderGroup;
import com.fashion.backend.modules.order.dto.response.OrderResponse;
import com.fashion.backend.modules.order.entity.Order;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.user.entity.User;
import com.fashion.backend.modules.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AdminOrderPageTest {
    @Autowired OrderService orders;
    @Autowired OrderRepository repository;
    @Autowired UserRepository users;
    @Autowired EntityManager entityManager;

    @Test
    void paginatesAndFiltersOrdersWithStableOrderingAndGlobalTotals() {
        User buyer = users.save(User.builder().fullName("Khách kiểm thử")
                .email("order-page-" + UUID.randomUUID() + "@example.test").password("unused").build());
        var original = repository.sumOrderTotals();
        var ids = new ArrayList<Long>();
        for (var status : List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPING,
                OrderStatus.DELIVERED, OrderStatus.REFUND_REQUIRED, OrderStatus.CANCELLED)) {
            ids.add(repository.save(Order.builder().user(buyer).status(status)
                    .totalAmount(new BigDecimal("100.00")).receiverName("Khách kiểm thử")
                    .receiverPhone("0900000000").shippingAddress("Địa chỉ kiểm thử").build()).getId());
        }
        repository.flush();
        entityManager.createNativeQuery("update orders set created_at = timestamp '2199-01-01 00:00:00' where user_id = :buyer")
                .setParameter("buyer", buyer.getId()).executeUpdate();
        entityManager.clear();

        var first = orders.getAdminOrderPage(0, AdminOrderGroup.ALL);
        var second = orders.getAdminOrderPage(1, AdminOrderGroup.ALL);
        assertEquals(5, first.orders().getSize());
        assertEquals(List.of(ids.get(5), ids.get(4), ids.get(3), ids.get(2), ids.get(1)),
                first.orders().getContent().stream().map(OrderResponse::getId).toList());
        assertEquals(ids.get(0), second.orders().getContent().getFirst().getId());
        assertEquals(original.getOrderCount() + 6, first.totalOrderCount());
        assertEquals(0, original.getOrderValue().add(new BigDecimal("600")).compareTo(first.totalOrderValue()));

        var active = orders.getAdminOrderPage(0, AdminOrderGroup.IN_PROGRESS);
        assertEquals(List.of(ids.get(4), ids.get(2), ids.get(1), ids.get(0)),
                active.orders().getContent().stream().map(OrderResponse::getId).filter(ids::contains).toList());
        assertEquals(first.totalOrderCount(), active.totalOrderCount());
        assertEquals(first.totalOrderValue(), active.totalOrderValue());
        assertEquals(ids.get(3), orders.getAdminOrderPage(0, AdminOrderGroup.DELIVERED)
                .orders().getContent().getFirst().getId());
        assertEquals(ids.get(5), orders.getAdminOrderPage(0, AdminOrderGroup.CANCELLED)
                .orders().getContent().getFirst().getId());
        assertTrue(orders.getAdminOrderPage(100, AdminOrderGroup.ALL).orders().getContent().isEmpty());
    }
}
