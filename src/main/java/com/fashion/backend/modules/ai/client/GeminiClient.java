package com.fashion.backend.modules.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashion.backend.modules.ai.AdviceSource;
import com.fashion.backend.modules.ai.dto.request.AIRecommendRequest;
import com.fashion.backend.modules.ai.dto.response.AIProductItemResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Component
public class GeminiClient {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final int requestsPerMinute;
    private final int requestsPerDay;

    private Instant currentMinute = Instant.EPOCH;
    private Instant currentDay = Instant.EPOCH;
    private int minuteCount;
    private int dayCount;

    public GeminiClient(
            RestTemplateBuilder builder,
            ObjectMapper objectMapper,
            @Value("${gemini.api.key:}") String apiKey,
            @Value("${gemini.api.model:gemini-3.5-flash-lite}") String model,
            @Value("${gemini.api.requests-per-minute:6}") int requestsPerMinute,
            @Value("${gemini.api.requests-per-day:100}") int requestsPerDay) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(6))
                .setReadTimeout(Duration.ofSeconds(12))
                .build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey.trim();
        this.model = model.trim();
        this.requestsPerMinute = requestsPerMinute;
        this.requestsPerDay = requestsPerDay;
    }

    public record Advice(String text, AdviceSource source) {}

    public Advice generateStylingAdvice(AIRecommendRequest request, List<AIProductItemResponse> products) {
        if (products.isEmpty() || !request.isGenerateAdvice() || apiKey.isEmpty() || model.isEmpty()
                || !reserveRequest()) {
            return catalogAdvice(products);
        }

        Map<String, Object> textPart = Map.of("text", buildPrompt(request, products));
        Map<String, Object> content = Map.of("parts", List.of(textPart));
        Map<String, Object> body = Map.of(
                "contents", List.of(content),
                "generationConfig", Map.of("maxOutputTokens", 256));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);
        try {
            String response = restTemplate.postForObject(
                    ENDPOINT, new HttpEntity<>(body, headers), String.class, model);
            if (response != null) {
                JsonNode candidate = objectMapper.readTree(response).path("candidates").path(0);
                if ("STOP".equals(candidate.path("finishReason").asText())) {
                    StringBuilder text = new StringBuilder();
                    for (JsonNode part : candidate.path("content").path("parts")) {
                        if (!part.path("thought").asBoolean() && part.path("text").isTextual()) {
                            text.append(part.path("text").asText());
                        }
                    }
                    if (!text.toString().isBlank()) {
                        return new Advice(text.toString().trim(), AdviceSource.GEMINI);
                    }
                }
            }
        } catch (RestClientResponseException ex) {
            log.warn("Gemini trả HTTP {}. Dùng gợi ý từ danh mục.", ex.getStatusCode().value());
        } catch (RestClientException | IOException ex) {
            log.warn("Không nhận được phản hồi Gemini hợp lệ. Dùng gợi ý từ danh mục.");
        }

        return catalogAdvice(products);
    }

    private synchronized boolean reserveRequest() {
        Instant now = Instant.now();
        Instant minute = now.truncatedTo(ChronoUnit.MINUTES);
        Instant day = now.truncatedTo(ChronoUnit.DAYS);
        if (!currentMinute.equals(minute)) {
            currentMinute = minute;
            minuteCount = 0;
        }
        if (!currentDay.equals(day)) {
            currentDay = day;
            dayCount = 0;
        }
        if (minuteCount >= requestsPerMinute || dayCount >= requestsPerDay) {
            return false;
        }
        minuteCount++;
        dayCount++;
        return true;
    }

    private String buildPrompt(AIRecommendRequest req, List<AIProductItemResponse> products) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là Chuyên gia Giám tuyển Phong cách Thời trang Cao cấp (Senior Haute Couture Stylist) tại Bespoke Atelier.\n");
        sb.append("Nhiệm vụ của bạn: Viết lời tư vấn và bình giải nghệ thuật phối đồ (từ 2 đến 3 câu tinh tế, sang trọng, trang nhã bằng tiếng Việt) ");
        sb.append("dựa trên các sản phẩm có trong danh sách bên dưới.\n\n");

        sb.append("Thông tin khách hàng mong muốn:\n");
        sb.append("- Dịp sử dụng: ").append(req.getOccasion()).append("\n");
        sb.append("- Phong cách chủ đạo: ").append(req.getStyle()).append("\n");
        if (req.getPreferredColor() != null) sb.append("- Tone màu ưu tiên: ").append(req.getPreferredColor()).append("\n");
        if (req.getBudgetMax() != null) sb.append("- Ngân sách: Khoảng ").append(req.getBudgetMax()).append(" VNĐ\n");

        sb.append("\nSản phẩm được gợi ý:\n");
        for (int i = 0; i < products.size(); i++) {
            AIProductItemResponse p = products.get(i);
            sb.append(i + 1).append(". ")
              .append(p.getName()).append(" (Chất liệu: ").append(p.getMaterial() != null ? p.getMaterial() : "Cao cấp")
              .append(", Giá: ").append(p.getPrice()).append(" VNĐ, Thương hiệu: ").append(p.getBrand()).append(")\n");
        }

        sb.append("\nQuy tắc bắt buộc:\n");
        sb.append("1. Chỉ nhắc đến tên các tác phẩm có trong danh sách trên, tuyệt đối không bịa thêm sản phẩm mới hay giá cả.\n");
        sb.append("2. Giải thích ngắn gọn vì sao những món được gợi ý hợp với dịp sử dụng và phong cách đã chọn.\n");
        sb.append("3. Giọng văn lịch thiệp, quý phái của thời trang Bespoke xa xỉ.");

        return sb.toString();
    }

    private Advice catalogAdvice(List<AIProductItemResponse> products) {
        String names = products.stream()
                .map(AIProductItemResponse::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        String text = names.isBlank()
                ? "Chưa tìm thấy sản phẩm phù hợp. Bạn có thể điều chỉnh các tiêu chí."
                : "Các sản phẩm phù hợp nhất trong danh mục: " + names
                        + ". Xem từng sản phẩm để chọn kích cỡ và màu còn hàng.";
        return new Advice(text, AdviceSource.CATALOG);
    }
}
