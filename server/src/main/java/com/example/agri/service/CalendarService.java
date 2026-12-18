package com.example.agri.service;

import com.example.agri.common.BusinessException;
import com.example.agri.dto.request.AppointmentRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class CalendarService {
    private static final Logger log = LoggerFactory.getLogger(CalendarService.class);

    private final ObjectMapper mapper;
    private final String endpoint;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public CalendarService(ObjectMapper mapper, @Value("${app.calendar.url:}") String endpoint) {
        this.mapper = mapper;
        this.endpoint = endpoint == null ? "" : endpoint.trim();
    }

    public CalendarResult create(AppointmentRequest request, Long userId) {
        if (endpoint.isBlank()) {
            return new CalendarResult("LOCAL-CAL-" + System.currentTimeMillis(), true,
                    "未配置日历服务，使用本地轨迹");
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("userId", userId);
            payload.put("expertName", request.expertName());
            payload.put("appointmentTime", request.appointmentTime());
            payload.put("topic", request.topic());

            HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client.send(
                    httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() == 409) {
                throw new BusinessException(409, "该专家在所选时间已有预约，请调整时间");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("日历服务返回状态码 " + response.statusCode());
            }
            JsonNode node = mapper.readTree(response.body());
            String traceId = node.path("traceId").asText(
                    node.path("eventId").asText("CAL-" + System.currentTimeMillis()));
            return new CalendarResult(traceId, false, null);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("跨进程日历服务调用失败，降级为本地轨迹：{}", e.getMessage());
            return new CalendarResult("LOCAL-CAL-" + System.currentTimeMillis(), true,
                    "日历服务异常，已降级为本地轨迹");
        }
    }

    public boolean configured() {
        return !endpoint.isBlank();
    }

    public record CalendarResult(String traceId, boolean degraded, String degradeReason) {
    }
}
