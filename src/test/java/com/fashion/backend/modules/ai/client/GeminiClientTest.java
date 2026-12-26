package com.fashion.backend.modules.ai.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashion.backend.modules.ai.AdviceSource;
import com.fashion.backend.modules.ai.dto.request.AIRecommendRequest;
import com.fashion.backend.modules.ai.dto.response.AIProductItemResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiClientTest {
    private static final String MODEL = "gemini-3.5-flash-lite";
    private static final String URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";
    private static final List<AIProductItemResponse> PRODUCTS =
            List.of(AIProductItemResponse.builder().name("Áo khoác thử").build());

    private final MockServerRestTemplateCustomizer customizer = new MockServerRestTemplateCustomizer();
    private final GeminiClient client = new GeminiClient(
            new RestTemplateBuilder(customizer), new ObjectMapper(), "local-test-key", MODEL, 6, 1);

    @Test
    void doesNotCallGeminiForClientsWithoutExplicitRequest() {
        GeminiClient.Advice advice = client.generateStylingAdvice(preferences(false), PRODUCTS);

        assertEquals(AdviceSource.CATALOG, advice.source());
        assertTrue(advice.text().contains("Áo khoác thử"));
        customizer.getServer().verify();
    }

    @Test
    void labelsGeminiResponseAndStopsCallingWhenDailyLimitIsReached() {
        customizer.getServer().expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "local-test-key"))
                .andExpect(jsonPath("$.generationConfig.maxOutputTokens").value(256))
                .andRespond(withSuccess("""
                        {"candidates":[{"finishReason":"STOP","content":{"parts":[
                          {"thought":true,"text":"Internal thought"},
                          {"text":"Chọn áo khoác thử."}
                        ]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiClient.Advice advice = client.generateStylingAdvice(preferences(true), PRODUCTS);
        assertEquals(new GeminiClient.Advice("Chọn áo khoác thử.", AdviceSource.GEMINI), advice);
        assertEquals(AdviceSource.CATALOG, client.generateStylingAdvice(preferences(true), PRODUCTS).source());
        customizer.getServer().verify();
    }

    @Test
    void providerRateLimitFallsBackToCatalog() {
        customizer.getServer().expect(requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        GeminiClient.Advice advice = client.generateStylingAdvice(preferences(true), PRODUCTS);
        assertEquals(AdviceSource.CATALOG, advice.source());
        assertTrue(advice.text().contains("Áo khoác thử"));
        customizer.getServer().verify();
    }

    @Test
    void truncatedProviderReplyFallsBackToCatalog() {
        customizer.getServer().expect(requestTo(URL)).andRespond(withSuccess("""
                {"candidates":[{"finishReason":"MAX_TOKENS","content":{"parts":[{"text":"Incomplete"}]}}]}
                """, MediaType.APPLICATION_JSON));

        assertEquals(AdviceSource.CATALOG, client.generateStylingAdvice(preferences(true), PRODUCTS).source());
        customizer.getServer().verify();
    }

    private AIRecommendRequest preferences(boolean generateAdvice) {
        return AIRecommendRequest.builder()
                .occasion("Dạ tiệc")
                .style("Tối giản")
                .generateAdvice(generateAdvice)
                .build();
    }
}
