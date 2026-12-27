package com.fashion.backend.modules.user.service;

import com.fashion.backend.common.exception.ConflictException;
import com.fashion.backend.common.exception.ResourceNotFoundException;
import com.fashion.backend.modules.ai.repository.AIRecommendationRepository;
import com.fashion.backend.modules.auth.repository.PasswordResetCodeRepository;
import com.fashion.backend.modules.cart.entity.Cart;
import com.fashion.backend.modules.cart.repository.CartRepository;
import com.fashion.backend.modules.order.repository.OrderRepository;
import com.fashion.backend.modules.user.dto.response.AdminCustomerDetailResponse;
import com.fashion.backend.modules.user.entity.CustomerStatus;
import com.fashion.backend.modules.user.entity.User;
import com.fashion.backend.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class AdminCustomerManagementService {

    private final UserRepository users;
    private final OrderRepository orders;
    private final CartRepository carts;
    private final AIRecommendationRepository recommendations;
    private final PasswordResetCodeRepository resetCodes;
    private final AdminCustomerService customers;
    private final PasswordEncoder passwordEncoder;

    public AdminCustomerDetailResponse create(String email, String fullName) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Email đã được sử dụng.");
        }

        // Discard the random initial credential. The customer sets their password by email.
        User user = users.save(User.builder()
                .email(normalizedEmail)
                .fullName(fullName.trim())
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .build());
        carts.save(Cart.builder().user(user).build());
        return new AdminCustomerDetailResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getStatus(), user.getCreatedAt(), List.of());
    }

    public AdminCustomerDetailResponse updateName(Long id, String fullName) {
        customerForUpdate(id).setFullName(fullName.trim());
        return customers.getById(id);
    }

    public AdminCustomerDetailResponse updateStatus(Long id, CustomerStatus status) {
        User user = customerForUpdate(id);
        if (user.getStatus() != status) {
            user.setStatus(status);
            user.setSessionVersion(user.getSessionVersion() + 1);
        }
        return customers.getById(id);
    }

    public void delete(Long id) {
        User user = customerForUpdate(id);
        if (orders.existsByUserId(id)) {
            throw new ConflictException("Khách đã có đơn hàng. Bạn có thể khóa tài khoản để giữ lịch sử mua.");
        }
        resetCodes.deleteByUserId(id);
        recommendations.deleteByUserId(id);
        carts.findByUserId(id).ifPresent(carts::delete);
        users.delete(user);
    }

    private User customerForUpdate(Long id) {
        return users.lockCustomer(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng."));
    }
}
