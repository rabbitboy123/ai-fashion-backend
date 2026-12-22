package com.fashion.backend.modules.order.service;

import com.fashion.backend.common.constant.OrderStatus;
import com.fashion.backend.common.constant.PaymentMethod;
import com.fashion.backend.common.constant.PaymentStatus;
import com.fashion.backend.modules.order.entity.Order;
import com.fashion.backend.modules.order.entity.Payment;
import com.fashion.backend.modules.order.repository.OrderItemRepository;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.cart.repository.CartItemRepository;
import com.fashion.backend.modules.cart.repository.CartRepository;
import com.fashion.backend.modules.product.repository.ProductVariantRepository;
import com.fashion.backend.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ProductVariantRepository productVariantRepository;
    @Mock private UserRepository userRepository;
    @Mock private BankPaymentService bankPaymentService;

    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrderServiceImpl(orderRepository, orderItemRepository, cartRepository,
                cartItemRepository, productVariantRepository, userRepository, bankPaymentService);
    }

    @Test
    void cancellingCodOrderRestoresInventoryOnlyOnce() {
        Order order = order(OrderStatus.PENDING, PaymentMethod.COD);
        when(orderRepository.findById(21L)).thenReturn(Optional.of(order));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.updateOrderStatus(21L, OrderStatus.CANCELLED);
        service.updateOrderStatus(21L, OrderStatus.CANCELLED);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(bankPaymentService, times(1)).releaseInventory(order);
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void cancellingPaidBankTransferMovesOrderToRefundRequiredWithoutRestocking() {
        Order order = order(OrderStatus.CONFIRMED, PaymentMethod.BANK_TRANSFER);
        Payment payment = Payment.builder()
                .order(order)
                .paymentReference("DH000021")
                .status(PaymentStatus.REFUND_REQUIRED)
                .build();
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));
        when(orderRepository.findById(21L)).thenReturn(Optional.of(order));
        when(bankPaymentService.findForOrder(21L)).thenReturn(payment);
        doAnswer(invocation -> {
            order.setStatus(OrderStatus.REFUND_REQUIRED);
            payment.setStatus(PaymentStatus.REFUND_REQUIRED);
            return null;
        }).when(bankPaymentService).cancelPendingPayment(21L);

        var response = service.updateOrderStatus(21L, OrderStatus.CANCELLED);

        assertEquals(OrderStatus.REFUND_REQUIRED, response.getStatus());
        assertEquals(PaymentStatus.REFUND_REQUIRED, response.getPaymentStatus());
        verify(bankPaymentService, never()).releaseInventory(order);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void deliveredOrderCannotBeCancelledThroughAdminStatusUpdate() {
        Order order = order(OrderStatus.DELIVERED, PaymentMethod.COD);
        when(orderRepository.findById(21L)).thenReturn(Optional.of(order));
        when(orderRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(order));

        assertThrows(com.fashion.backend.common.exception.BadRequestException.class,
                () -> service.updateOrderStatus(21L, OrderStatus.CANCELLED));

        verify(bankPaymentService, never()).releaseInventory(any(Order.class));
        verify(orderRepository, never()).save(any(Order.class));
    }

    private Order order(OrderStatus status, PaymentMethod method) {
        return Order.builder()
                .id(21L)
                .status(status)
                .paymentMethod(method)
                .totalAmount(new BigDecimal("250000"))
                .build();
    }
}
