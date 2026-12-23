package com.fashion.backend.config;

import com.fashion.backend.modules.cart.repository.CartRepository;
import com.fashion.backend.modules.product.repository.CategoryRepository;
import com.fashion.backend.modules.product.repository.ColorRepository;
import com.fashion.backend.modules.product.repository.ProductRepository;
import com.fashion.backend.modules.product.repository.ProductVariantRepository;
import com.fashion.backend.modules.product.repository.SizeRepository;
import com.fashion.backend.modules.user.entity.User;
import com.fashion.backend.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private SizeRepository sizeRepository;
    @Mock private ColorRepository colorRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private UserRepository userRepository;
    @Mock private CartRepository cartRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private DataInitializer initializer;

    @Test
    void doesNotCreateAdminWithoutExplicitCredentials() {
        ReflectionTestUtils.invokeMethod(initializer, "seedAdminUser");

        verifyNoInteractions(userRepository, passwordEncoder, cartRepository);
    }

    @Test
    void rejectsIncompleteOrWeakBootstrapConfiguration() {
        ReflectionTestUtils.setField(initializer, "bootstrapAdminEmail", "admin@example.test");
        assertThrows(IllegalStateException.class,
                () -> ReflectionTestUtils.invokeMethod(initializer, "seedAdminUser"));

        ReflectionTestUtils.setField(initializer, "bootstrapAdminPassword", "short");
        assertThrows(IllegalStateException.class,
                () -> ReflectionTestUtils.invokeMethod(initializer, "seedAdminUser"));
        verifyNoInteractions(userRepository, passwordEncoder, cartRepository);
    }

    @Test
    void createsAdminOnlyFromConfiguredCredentials() {
        ReflectionTestUtils.setField(initializer, "bootstrapAdminEmail", "admin@example.test");
        ReflectionTestUtils.setField(initializer, "bootstrapAdminPassword", "long-test-password");
        when(userRepository.existsByEmail("admin@example.test")).thenReturn(false);
        when(passwordEncoder.encode("long-test-password")).thenReturn("encoded-value");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReflectionTestUtils.invokeMethod(initializer, "seedAdminUser");

        verify(userRepository).save(argThat(user -> user.getEmail().equals("admin@example.test")
                && user.getPassword().equals("encoded-value")));
        verify(cartRepository).save(any());
    }

    @Test
    void doesNotOverwriteExistingAdminAccount() {
        ReflectionTestUtils.setField(initializer, "bootstrapAdminEmail", "admin@example.test");
        ReflectionTestUtils.setField(initializer, "bootstrapAdminPassword", "long-test-password");
        when(userRepository.existsByEmail("admin@example.test")).thenReturn(true);

        ReflectionTestUtils.invokeMethod(initializer, "seedAdminUser");

        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder, cartRepository);
    }
}
