package com.fashion.backend.modules.auth.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class ResendResetCodeSender implements ResetCodeSender {

    private final RestClient resendRestClient;
    private final String apiKey;
    private final String fromAddress;

    public ResendResetCodeSender(@Qualifier("resendRestClient") RestClient resendRestClient,
                                 @Value("${app.mail.resend-api-key:}") String apiKey,
                                 @Value("${app.mail.from:}") String fromAddress) {
        this.resendRestClient = resendRestClient;
        this.apiKey = apiKey;
        this.fromAddress = fromAddress;
    }

    @Override
    public void send(String recipient, String code, long expirationMinutes) {
        if (apiKey.isBlank() || fromAddress.isBlank()) {
            throw new ResetCodeDeliveryException("Resend is not configured");
        }

        String message = "Mã xác minh của bạn là " + code + ". Mã có hiệu lực trong "
                + expirationMinutes + " phút. Nếu bạn không yêu cầu, hãy bỏ qua email này.";
        try {
            resendRestClient.post()
                    .uri("/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .body(Map.of(
                            "from", fromAddress,
                            "to", new String[]{recipient},
                            "subject", "Mã đặt lại mật khẩu",
                            "text", message))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new ResetCodeDeliveryException("Resend rejected the password reset email", ex);
        }
    }
}
