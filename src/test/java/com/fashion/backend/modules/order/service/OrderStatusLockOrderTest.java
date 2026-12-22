package com.fashion.backend.modules.order.service;

import com.fashion.backend.common.constant.OrderStatus;
import com.fashion.backend.common.constant.PaymentMethod;
import com.fashion.backend.modules.cart.repository.CartItemRepository;
import com.fashion.backend.modules.cart.repository.CartRepository;
import com.fashion.backend.modules.order.entity.Order;
import com.fashion.backend.modules.order.repository.OrderItemRepository;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.product.repository.ProductVariantRepository;
import com.fashion.backend.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderStatusLockOrderTest {
    @Mock OrderRepository orderRepository;
    @Mock OrderItemRepository orderItemRepository;
    @Mock CartRepository cartRepository;
    @Mock CartItemRepository cartItemRepository;
    @Mock ProductVariantRepository productVariantRepository;
    @Mock UserRepository userRepository;
    @Mock BankPaymentService bankPaymentService;

    @Test
    void bankTransferStatusLocksPaymentBeforeOrder() {
        Order order = Order.builder().id(21L).paymentMethod(PaymentMethod.BANK_TRANSFER)
                .status(OrderStatus.PENDING).totalAmount(BigDecimal.ONE).build();
        when(orderRepository.findById(21L)).thenReturn(Optional.of(order));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderServiceImpl service = new OrderServiceImpl(orderRepository, orderItemRepository,
                cartRepository, cartItemRepository, productVariantRepository, userRepository,
                bankPaymentService);
        service.updateOrderStatus(21L, OrderStatus.CANCELLED);

        InOrder locks = inOrder(bankPaymentService, orderRepository);
        locks.verify(orderRepository).findById(21L);
        locks.verify(bankPaymentService).lockForOrder(21L);
        locks.verify(orderRepository).findByIdForUpdate(21L);
    }
}
