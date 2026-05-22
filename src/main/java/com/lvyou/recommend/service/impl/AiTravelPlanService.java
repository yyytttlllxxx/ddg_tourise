package com.lvyou.recommend.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.config.AppProperties;
import com.lvyou.recommend.dto.AiTravelPlanRequest;
import jakarta.annotation.PreDestroy;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class AiTravelPlanService {

    private static final String DEFAULT_MODEL = "qwen-turbo";
    private static final long STREAM_TIMEOUT_MS = 180000L;

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

    public AiTravelPlanService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10000);
        requestFactory.setReadTimeout(90000);
        this.restTemplate = new RestTemplate(requestFactory);
    }

    @PreDestroy
    public void shutdown() {
        streamExecutor.shutdownNow();
    }

    public Map<String, Object> generatePlan(AiTravelPlanRequest request) {
        AppProperties.Ai ai = requireAiConfig();
        String model = safeText(ai.getModel(), DEFAULT_MODEL);
        Map<String, Object> payload = buildChatPayload(request, ai, model, false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(ai.getApiKey().trim());

        try {
            Map<String, Object> body = restTemplate.postForObject(
                normalizeBaseUrl(ai.getBaseUrl()) + "/chat/completions",
                new HttpEntity<>(payload, headers),
                Map.class
            );
            return parseResponse(body, request, ai);
        } catch (RestClientResponseException e) {
            throw new ApiException(Math.max(e.getStatusCode().value(), 500),
                buildServiceErrorMessage(e, model));
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(502, "AI服务调用失败，请稍后重试");
        }
    }

    public SseEmitter streamPlan(AiTravelPlanRequest request) {
        AppProperties.Ai ai = requireAiConfig();
        String model = safeText(ai.getModel(), DEFAULT_MODEL);
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        streamExecutor.execute(() -> streamFromDashScope(request, ai, model, emitter));
        return emitter;
    }

    private void streamFromDashScope(AiTravelPlanRequest request,
                                     AppProperties.Ai ai,
                                     String model,
                                     SseEmitter emitter) {
        HttpURLConnection connection = null;
        try {
            Map<String, Object> payload = buildChatPayload(request, ai, model, true);
            connection = (HttpURLConnection) URI.create(normalizeBaseUrl(ai.getBaseUrl()) + "/chat/completions")
                .toURL()
                .openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout((int) STREAM_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            connection.setRequestProperty(HttpHeaders.AUTHORIZATION, "Bearer " + ai.getApiKey().trim());

            try (OutputStream outputStream = connection.getOutputStream()) {
                objectMapper.writeValue(outputStream, payload);
            }

            int status = connection.getResponseCode();
            if (status >= 400) {
                sendError(emitter, buildServiceErrorMessage(status, readStream(connection.getErrorStream()), model));
                return;
            }

            sendEvent(emitter, "meta", Map.of("model", model));
            try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        sendEvent(emitter, "done", Map.of("done", true));
                        emitter.complete();
                        return;
                    }
                    handleStreamChunk(emitter, data);
                }
            }
            sendEvent(emitter, "done", Map.of("done", true));
            emitter.complete();
        } catch (Exception e) {
            sendError(emitter, "AI流式输出失败，请稍后重试");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void handleStreamChunk(SseEmitter emitter, String data) {
        try {
            Map<String, Object> chunk = objectMapper.readValue(data, new TypeReference<>() {
            });
            Object choicesValue = chunk.get("choices");
            if (choicesValue instanceof List<?> choices && !choices.isEmpty()) {
                Object firstChoice = choices.get(0);
                if (firstChoice instanceof Map<?, ?> choiceMap) {
                    Object deltaValue = choiceMap.get("delta");
                    if (deltaValue instanceof Map<?, ?> deltaMap) {
                        Object contentValue = deltaMap.get("content");
                        if (contentValue != null) {
                            String content = String.valueOf(contentValue);
                            if (!content.isEmpty()) {
                                sendEvent(emitter, "delta", Map.of("content", content));
                            }
                        }
                    }
                }
            }
            Object usage = chunk.get("usage");
            if (usage != null) {
                sendEvent(emitter, "usage", Map.of("usage", usage));
            }
        } catch (Exception ignored) {
            // Ignore malformed heartbeat chunks and keep the stream alive.
        }
    }

    private AppProperties.Ai requireAiConfig() {
        AppProperties.Ai ai = appProperties.getAi();
        if (ai == null || !StringUtils.hasText(ai.getApiKey())) {
            throw new ApiException(500, "AI行程规划未配置，请在后端.env中设置 DASHSCOPE_API_KEY");
        }
        return ai;
    }

    private Map<String, Object> buildChatPayload(AiTravelPlanRequest request,
                                                 AppProperties.Ai ai,
                                                 String model,
                                                 boolean stream) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("messages", List.of(
            Map.of(
                "role", "system",
                "content", "你是专业中文旅行规划师。请给出可执行、紧凑、按天组织的旅行计划，避免空泛宣传。"
            ),
            Map.of("role", "user", "content", buildPrompt(request))
        ));
        payload.put("temperature", ai.getTemperature());
        payload.put("max_tokens", Math.max(ai.getMaxTokens(), 800));
        if (stream) {
            payload.put("stream", true);
        }
        if (ai.isEnableSearch()) {
            payload.put("enable_search", true);
        }
        return payload;
    }

    private Map<String, Object> parseResponse(Map<String, Object> body,
                                              AiTravelPlanRequest request,
                                              AppProperties.Ai ai) {
        if (body == null) {
            throw new ApiException(502, "AI服务没有返回内容");
        }

        String content = "";
        Object choicesValue = body.get("choices");
        if (choicesValue instanceof List<?> choices && !choices.isEmpty()) {
            Object firstChoice = choices.get(0);
            if (firstChoice instanceof Map<?, ?> choiceMap) {
                Object messageValue = choiceMap.get("message");
                if (messageValue instanceof Map<?, ?> messageMap) {
                    Object contentValue = messageMap.get("content");
                    content = contentValue == null ? "" : String.valueOf(contentValue);
                }
            }
        }

        if (!StringUtils.hasText(content)) {
            throw new ApiException(502, "AI服务返回内容为空");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("plan", content.trim());
        result.put("model", body.getOrDefault("model", safeText(ai.getModel(), DEFAULT_MODEL)));
        result.put("usage", body.get("usage"));
        result.put("request", summarizeRequest(request));
        return result;
    }

    private String buildPrompt(AiTravelPlanRequest request) {
        List<String> lines = new ArrayList<>();
        lines.add("请根据以下信息生成一份中文旅游行程规划：");
        lines.add("目的地：" + request.getDestination());
        lines.add("行程天数：" + safeDays(request.getDays()) + "天");
        addLine(lines, "出发地", request.getDepartureCity());
        addLine(lines, "出行时间", request.getTravelTime());
        addLine(lines, "出行人数", request.getTravelers());
        addLine(lines, "预算", request.getBudget());
        addLine(lines, "旅行节奏", request.getPace());
        if (request.getPreferences() != null && !request.getPreferences().isEmpty()) {
            lines.add("兴趣偏好：" + String.join("、", request.getPreferences()));
        }
        addLine(lines, "补充需求", request.getExtraRequirements());
        lines.add("");
        lines.add("输出要求：");
        lines.add("1. 先给出整体路线概览、适合人群和预算判断。");
        lines.add("2. 按第1天、第2天这样的结构输出，每天包含上午、下午、晚上安排。");
        lines.add("3. 每天补充交通动线、用餐建议和时间预估。");
        lines.add("4. 给出住宿区域建议、预算分配、避坑提醒和雨天/体力不足备选方案。");
        lines.add("5. 如果信息不足，请基于常见游客场景做合理假设，并在开头简要说明。");
        return String.join("\n", lines);
    }

    private void addLine(List<String> lines, String label, String value) {
        if (StringUtils.hasText(value)) {
            lines.add(label + "：" + value.trim());
        }
    }

    private Map<String, Object> summarizeRequest(AiTravelPlanRequest request) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("destination", request.getDestination());
        summary.put("days", safeDays(request.getDays()));
        summary.put("preferences", request.getPreferences());
        return summary;
    }

    private int safeDays(Integer days) {
        return days == null ? 3 : Math.max(1, Math.min(days, 30));
    }

    private String safeText(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private String normalizeBaseUrl(String baseUrl) {
        String value = safeText(baseUrl, "https://dashscope.aliyuncs.com/compatible-mode/v1");
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private String buildServiceErrorMessage(RestClientResponseException e, String model) {
        return buildServiceErrorMessage(e.getStatusCode().value(), e.getResponseBodyAsString(), model);
    }

    private String buildServiceErrorMessage(int status, String responseBody, String model) {
        String message = extractErrorMessage(responseBody);
        if (status == 403 && message.toLowerCase().contains("access to model denied")) {
            return "AI模型无调用权限：当前百炼API Key不能调用 " + model
                + "。请在阿里云百炼控制台开通该模型，或把后端.env里的 DASHSCOPE_MODEL 改成你已开通的模型。原始错误："
                + message;
        }
        return "AI服务调用失败：" + message;
    }

    private String extractErrorMessage(String responseBody) {
        if (!StringUtils.hasText(responseBody)) {
            return "接口无错误详情";
        }
        try {
            Map<String, Object> body = objectMapper.readValue(responseBody, new TypeReference<>() {
            });
            Object errorValue = body.get("error");
            if (errorValue instanceof Map<?, ?> errorMap) {
                Object message = errorMap.get("message");
                if (message != null) return String.valueOf(message);
            }
            Object message = body.get("message");
            return message == null ? responseBody : String.valueOf(message);
        } catch (Exception ignored) {
            return responseBody;
        }
    }

    private String readStream(InputStream stream) {
        if (stream == null) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
            return builder.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void sendEvent(SseEmitter emitter, String name, Object data) throws java.io.IOException {
        emitter.send(SseEmitter.event().name(name).data(data));
    }

    private void sendError(SseEmitter emitter, String message) {
        try {
            sendEvent(emitter, "error", Map.of("message", message));
        } catch (Exception ignored) {
            // Client may already be disconnected.
        } finally {
            emitter.complete();
        }
    }
}
