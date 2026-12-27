package com.fashion.backend.modules.user.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashion.backend.modules.auth.service.ResetCodeSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.bootstrap.admin-email=admin-onboarding@example.test",
        "app.bootstrap.admin-password=Onboarding-test-only"
})
@AutoConfigureMockMvc
class AdminCustomerOnboardingTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockBean ResetCodeSender mail;

    @Test
    void createsCustomerWhoSetsTheirOwnPasswordByEmail() throws Exception {
        String admin = login("admin-onboarding@example.test", "Onboarding-test-only");
        String email = "new-" + UUID.randomUUID() + "@example.test";
        String fullName = "Khách kiểm thử";
        Map<String, String> customer = Map.of("email", email.toUpperCase(java.util.Locale.ROOT), "fullName", fullName);

        submit("/api/admin/customers", customer, null).andExpect(status().isUnauthorized());
        submit("/api/admin/customers", customer, admin)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.fullName").value(fullName))
                .andExpect(jsonPath("$.data.password").doesNotExist());
        submit("/api/admin/customers", Map.of("email", email, "fullName", "Tên khác"), admin)
                .andExpect(status().isConflict());
        submit("/api/auth/login", Map.of("email", email, "password", "Test-password"), null)
                .andExpect(status().isBadRequest());
        verifyNoInteractions(mail);

        submit("/api/auth/forgot-password", Map.of("email", email), null).andExpect(status().isAccepted());
        var code = ArgumentCaptor.forClass(String.class);
        verify(mail).send(eq(email), code.capture(), anyLong());

        Map<String, String> reset = Map.of("email", email, "code", code.getValue(), "newPassword", "My-test-password");
        submit("/api/auth/reset-password", reset, null).andExpect(status().isOk());
        submit("/api/auth/reset-password", reset, null).andExpect(status().isBadRequest());

        String token = login(email, "My-test-password");
        mvc.perform(get("/api/cart").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
        submit("/api/admin/customers", customer, token).andExpect(status().isForbidden());
    }

    private String login(String email, String password) throws Exception {
        var response = submit("/api/auth/login", Map.of("email", email, "password", password), null)
                .andExpect(status().isOk()).andReturn().getResponse();
        return mapper.readTree(response.getContentAsString()).at("/data/accessToken").asText();
    }

    private ResultActions submit(String path, Map<String, String> body, String token) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return mvc.perform(request);
    }
}
