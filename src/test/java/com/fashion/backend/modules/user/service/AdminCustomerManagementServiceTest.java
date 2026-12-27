package com.fashion.backend.modules.user.service;

import com.fashion.backend.common.exception.ConflictException;
import com.fashion.backend.modules.ai.repository.AIRecommendationRepository;
import com.fashion.backend.modules.auth.repository.PasswordResetCodeRepository;
import com.fashion.backend.modules.cart.repository.CartRepository;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.user.entity.CustomerStatus;
import com.fashion.backend.modules.user.entity.User;
import com.fashion.backend.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminCustomerManagementServiceTest {
    @Mock UserRepository users;
    @Mock OrderRepository orders;
    @Mock CartRepository carts;
    @Mock AIRecommendationRepository recommendations;
    @Mock PasswordResetCodeRepository resetCodes;
    @Mock AdminCustomerService customers;
    @InjectMocks AdminCustomerManagementService management;

    @Test
    void repeatedLocksAreIdempotentAndUnlockDoesNotReviveOldSessions() {
        User user = User.builder().id(4L).build();
        when(users.lockCustomer(4L)).thenReturn(Optional.of(user));

        management.updateStatus(4L, CustomerStatus.LOCKED);
        management.updateStatus(4L, CustomerStatus.LOCKED);
        assertEquals(1, user.getSessionVersion());
        management.updateStatus(4L, CustomerStatus.ACTIVE);
        assertEquals(2, user.getSessionVersion());
        assertEquals(CustomerStatus.ACTIVE, user.getStatus());
    }

    @Test
    void preservesRelatedDataWhenCustomerHasOrders() {
        when(users.lockCustomer(4L)).thenReturn(Optional.of(User.builder().id(4L).build()));
        when(orders.existsByUserId(4L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> management.delete(4L));
        verifyNoInteractions(carts, recommendations, resetCodes);
        verify(users, never()).delete(any());
    }
}
