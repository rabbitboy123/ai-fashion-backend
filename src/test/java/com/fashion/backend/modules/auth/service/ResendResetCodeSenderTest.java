package com.fashion.backend.modules.auth.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.http.HttpMethod.POST;

class ResendResetCodeSenderTest {

    @Test
    void sendsResetCodeThroughResendApi() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.resend.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ResendResetCodeSender sender = new ResendResetCodeSender(
                builder.build(), "test-key", "onboarding@resend.dev");
        server.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"from":"onboarding@resend.dev","to":["user@example.test"],
                         "subject":"Mã đặt lại mật khẩu",
                         "text":"Mã xác minh của bạn là 123456. Mã có hiệu lực trong 10 phút. Nếu bạn không yêu cầu, hãy bỏ qua email này."}
                        """))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":\"email-test\"}"));

        sender.send("user@example.test", "123456", 10);

        server.verify();
    }

    @Test
    void refusesToSendWithoutCredentials() {
        ResendResetCodeSender sender = new ResendResetCodeSender(
                RestClient.create(), "", "onboarding@resend.dev");

        assertThrows(ResetCodeDeliveryException.class,
                () -> sender.send("user@example.test", "123456", 10));
    }

    @Test
    void rejectsProviderFailureWithoutExposingCode() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.resend.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ResendResetCodeSender sender = new ResendResetCodeSender(
                builder.build(), "test-key", "onboarding@resend.dev");
        server.expect(requestTo("https://api.resend.com/emails"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(ResetCodeDeliveryException.class,
                () -> sender.send("user@example.test", "123456", 10));
        server.verify();
    }
}
