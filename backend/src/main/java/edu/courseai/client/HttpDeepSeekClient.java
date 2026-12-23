package edu.courseai.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import edu.courseai.config.DeepSeekProperties;
import edu.courseai.model.ChatResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * 通过 OpenAI 兼容协议调用 DeepSeek /chat/completions。
 * base_url 默认 https://api.deepseek.com，支持在测试中指向本地桩服务。
 */
@Slf4j
public class HttpDeepSeekClient implements DeepSeekApi {

    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public HttpDeepSeekClient(DeepSeekProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .build();
    }

    @Override
    public String provider() {
        return "deepseek-http";
    }

    @Override
    public ChatResponse chat(String systemPrompt, String userPrompt) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException("DEEPSEEK_API_KEY 未配置，无法调用真实接口");
        }
        long start = System.currentTimeMillis();
        try {
            Map<String, Object> body = Map.of(
                    "model", properties.getModel(),
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userPrompt)),
                    "response_format", Map.of("type", "json_object"),
                    "temperature", 0.2,
                    "stream", false);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl().replaceAll("/$", "") + "/chat/completions"))
                    .timeout(Duration.ofMillis(properties.getRequestTimeoutMs()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            long durationMs = System.currentTimeMillis() - start;
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String snippet = response.body() == null ? "" : response.body().substring(0, Math.min(300, response.body().length()));
                throw new IllegalStateException("DeepSeek 返回 HTTP " + response.statusCode() + ": " + snippet);
            }

            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            JsonNode usage = root.path("usage");
            int promptTokens = usage.path("prompt_tokens").asInt(0);
            int completionTokens = usage.path("completion_tokens").asInt(0);
            int totalTokens = usage.path("total_tokens").asInt(promptTokens + completionTokens);
            return new ChatResponse(content, promptTokens, completionTokens, totalTokens, durationMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("调用 DeepSeek 被中断", e);
        } catch (Exception e) {
            log.warn("DeepSeek 调用失败，耗时 {}ms: {}", System.currentTimeMillis() - start, e.getMessage());
            if (e instanceof IllegalStateException ise) {
                throw ise;
            }
            throw new IllegalStateException("调用 DeepSeek 失败: " + e.getMessage(), e);
        }
    }
}
