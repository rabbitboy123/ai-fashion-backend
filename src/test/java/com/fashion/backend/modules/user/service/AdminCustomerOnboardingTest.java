package com.fashion.backend.modules.user.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fashion.backend.modules.auth.service.ResetCodeSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.bootstrap.admin-email=admin-onboarding@example.test",
        "app.bootstrap.admin-password=Onboarding-test-only"
})
class AdminCustomerOnboardingTest {
    @Autowired TestRestTemplate http;
    @MockBean ResetCodeSender mail;

    @Test
    void createsCustomerWhoSetsTheirOwnPasswordByEmail() throws Exception {
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        String admin = login("admin-onboarding@example.test", "Onboarding-test-only");
        String email = "new-" + UUID.randomUUID() + "@example.test";
        String fullName = "Khách kiểm thử";
        Map<String, String> customer = Map.of("email", email.toUpperCase(Locale.ROOT), "fullName", fullName);

        submit("/api/admin/customers", customer, null, 401);
        JsonNode created = submit("/api/admin/customers", customer, admin, 201).path("data");
        assertEquals(email, created.path("email").asText());
        assertEquals(fullName, created.path("fullName").asText());
        assertFalse(created.has("password"));
        submit("/api/admin/customers", Map.of("email", email, "fullName", "Tên khác"), admin, 409);
        submit("/api/auth/login", Map.of("email", email, "password", "Test-password"), null, 400);
        verifyNoInteractions(mail);

        submit("/api/auth/forgot-password", Map.of("email", email), null, 202);
        var code = ArgumentCaptor.forClass(String.class);
        verify(mail).send(eq(email), code.capture(), anyLong());

        Map<String, String> reset = Map.of("email", email, "code", code.getValue(), "newPassword", "My-test-password");
        submit("/api/auth/reset-password", reset, null, 200);
        submit("/api/auth/reset-password", reset, null, 400);

        String token = login(email, "My-test-password");
        var headers = new HttpHeaders();
        headers.setBearerAuth(token);
        var cart = http.exchange("/api/cart", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
        assertEquals(200, cart.getStatusCode().value());
        assertTrue(cart.getBody().at("/data/items").isArray());
        assertEquals(0, cart.getBody().at("/data/items").size());
        submit("/api/admin/customers", customer, token, 403);
    }

    private String login(String email, String password) throws Exception {
        return submit("/api/auth/login", Map.of("email", email, "password", password), null, 200)
                .at("/data/accessToken").asText();
    }

    private JsonNode submit(String path, Map<String, String> body, String token, int expected) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) headers.setBearerAuth(token);
        var response = http.postForEntity(path, new HttpEntity<>(body, headers), JsonNode.class);
        assertEquals(expected, response.getStatusCode().value(), path);
        return response.getBody();
    }
}
