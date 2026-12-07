package com.example.agri.service;

import com.example.agri.dto.response.KnowledgeHitVO;
import com.example.agri.dto.response.PrescriptionVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class AiClientService {
    private static final Logger log = LoggerFactory.getLogger(AiClientService.class);

    private final ObjectMapper objectMapper;
    private final Provider chat;
    private final Provider vision;
    private final Provider embedding;
    private final Path uploadRoot;
    private final HttpClient httpClient;

    private record Provider(String label, String baseUrl, String apiKey, String model) {
        boolean configured() {
            return present(baseUrl) && present(apiKey) && present(model);
        }

        boolean endpointConfigured() {
            return present(baseUrl) || present(apiKey) || present(model);
        }
    }

    public record PrescriptionDraft(
            String agentName,
            String formulation,
            String concentration,
            String dosagePerMu,
            String applicationWindow,
            String precautions
    ) {
    }

    public AiClientService(
            ObjectMapper objectMapper,
            @Value("${app.ai.base-url:}") String baseUrl,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.chat.base-url:}") String chatBaseUrl,
            @Value("${app.ai.chat.api-key:}") String chatApiKey,
            @Value("${app.ai.chat.model:}") String chatModel,
            @Value("${app.ai.vision.base-url:}") String visionBaseUrl,
            @Value("${app.ai.vision.api-key:}") String visionApiKey,
            @Value("${app.ai.vision.model:}") String visionModel,
            @Value("${app.ai.embedding.base-url:}") String embeddingBaseUrl,
            @Value("${app.ai.embedding.api-key:}") String embeddingApiKey,
            @Value("${app.ai.embedding.model:}") String embeddingModel,
            @Value("${app.ai.timeout-ms:15000}") long timeoutMs,
            @Value("${app.upload-dir:data/uploads}") String uploadDir) {
        this.objectMapper = objectMapper;
        this.chat = new Provider("文本模型", pick(chatBaseUrl, baseUrl), pick(chatApiKey, apiKey), trim(chatModel));
        this.vision = new Provider("视觉模型", pick(visionBaseUrl, baseUrl), pick(visionApiKey, apiKey), trim(visionModel));
        this.embedding = new Provider("Embedding模型", pick(embeddingBaseUrl, baseUrl),
                pick(embeddingApiKey, apiKey), trim(embeddingModel));
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeoutMs)).build();
    }

    @PostConstruct
    public void logStatus() {
        log.info("AI配置状态：文本={}({})，视觉={}({})，Embedding={}({})",
                chat.configured(), chat.baseUrl(),
                vision.configured(), vision.baseUrl(),
                embedding.configured(), embedding.baseUrl());
    }

    public boolean enabled() {
        return chat.configured() || vision.configured() || embedding.configured();
    }

    public String chat(String system, String user) {
        if (!chat.configured()) {
            warnIfPartial(chat);
            return null;
        }
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", chat.model());
        body.put("temperature", 0.1);
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", system);
        messages.addObject().put("role", "user").put("content", user);
        String response = post(chat, "/chat/completions", body);
        if (response == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("choices").path(0).path("message").path("content").asText(null);
        } catch (Exception e) {
            log.warn("解析AI对话响应失败：{}", e.getMessage());
            return null;
        }
    }

    public String recognizeDisease(List<String> imageUrls) {
        if (!vision.configured()) {
            warnIfPartial(vision);
            return null;
        }
        if (imageUrls == null || imageUrls.isEmpty()) {
            return null;
        }
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", vision.model());
        body.put("temperature", 0.1);
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system")
                .put("content", "你是农业病害识别助手。只输出病害名称，不要解释。");

        ObjectNode user = messages.addObject();
        user.put("role", "user");
        ArrayNode content = user.putArray("content");
        content.addObject().put("type", "text")
                .put("text", "识别图片中的农作物病害，只返回病害名称。");
        for (String url : imageUrls) {
            if (!present(url)) {
                continue;
            }
            ObjectNode image = content.addObject();
            image.put("type", "image_url");
            image.putObject("image_url").put("url", toModelImageUrl(url));
        }
        String response = post(vision, "/chat/completions", body);
        if (response == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(response);
            String text = root.path("choices").path(0).path("message").path("content").asText(null);
            if (!present(text)) {
                return null;
            }
            return text.trim().lines().findFirst().orElse("").replaceAll("^[\\s\\-•]+", "").trim();
        } catch (Exception e) {
            log.warn("解析图片识别响应失败：{}", e.getMessage());
            return null;
        }
    }

    public double[] embed(String text) {
        if (!embedding.configured()) {
            warnIfPartial(embedding);
            return null;
        }
        if (!present(text)) {
            return null;
        }
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", embedding.model());
        body.putArray("input").add(text);
        String response = post(embedding, "/embeddings", body);
        if (response == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode values = root.path("data").path(0).path("embedding");
            if (!values.isArray()) {
                return null;
            }
            List<Double> list = new ArrayList<>();
            for (JsonNode value : values) {
                list.add(value.asDouble());
            }
            double[] vector = new double[list.size()];
            for (int i = 0; i < list.size(); i++) {
                vector[i] = list.get(i);
            }
            log.info("Embedding模型调用成功：model={}, vectorDim={}", embedding.model(), vector.length);
            return vector;
        } catch (Exception e) {
            log.warn("解析Embedding响应失败：{}", e.getMessage());
            return null;
        }
    }

    public String explainPrescription(PrescriptionVO prescription, List<KnowledgeHitVO> references) {
        if (!chat.configured() || prescription == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("病害：").append(prescription.diseaseName()).append('\n');
        sb.append("启动指标：").append(prescription.startCondition()).append('\n');
        sb.append("药剂：").append(prescription.agentName()).append(' ').append(prescription.formulation()).append('\n');
        sb.append("浓度：").append(prescription.concentration()).append('\n');
        sb.append("亩用量：").append(prescription.dosagePerMu()).append('\n');
        sb.append("施药窗口：").append(prescription.applicationWindow()).append('\n');
        sb.append("资料片段：\n");
        if (references != null) {
            for (KnowledgeHitVO hit : references) {
                sb.append("【").append(hit.docNo()).append("】")
                        .append(hit.title()).append("：").append(hit.quote()).append('\n');
            }
        }
        return chat(
                "你是农技处方解释助手。只能依据给定资料解释处方，每一句结论后用【资料N】标注。" +
                        "不得新增药剂、浓度、亩用量。资料不足时明确说明。不要输出JSON。",
                sb.toString()
        );
    }

    public PrescriptionDraft extractPrescription(String crop, String disease, String reference) {
        if (!chat.configured()) {
            warnIfPartial(chat);
            return null;
        }
        String source = reference == null ? "" : reference;
        if (source.length() > 4000) {
            source = source.substring(0, 4000);
        }
        StringBuilder user = new StringBuilder();
        user.append("作物：").append(crop == null ? "" : crop).append('\n');
        user.append("病害：").append(disease == null ? "" : disease).append('\n');
        user.append("资料原文：\n").append(source);
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", chat.model());
        body.put("temperature", 0);
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content",
                "你是农业处方整理助手。只依据给定资料抽取处方字段，资料没有写的字段填空字符串。" +
                        "不得编造药剂、浓度、亩用量。只输出JSON，字段为：" +
                        "agentName, formulation, concentration, dosagePerMu, applicationWindow, precautions。");
        messages.addObject().put("role", "user").put("content", user.toString());
        String response = post(chat, "/chat/completions", body);
        if (response == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText(null);
            if (content == null) {
                return null;
            }
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            if (start < 0 || end <= start) {
                return null;
            }
            JsonNode obj = objectMapper.readTree(content.substring(start, end + 1));
            PrescriptionDraft draft = new PrescriptionDraft(
                    text(obj, "agentName"),
                    text(obj, "formulation"),
                    text(obj, "concentration"),
                    text(obj, "dosagePerMu"),
                    text(obj, "applicationWindow"),
                    text(obj, "precautions")
            );
            return draft.agentName() == null || draft.agentName().isBlank() ? null : draft;
        } catch (Exception e) {
            log.warn("解析AI抽取处方失败：{}", e.getMessage());
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText("").trim();
    }

    private String post(Provider provider, String path, ObjectNode body) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint(provider, path)))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + provider.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.warn("{}接口返回异常状态 {}：{}", provider.label(), response.statusCode(),
                        abbreviate(response.body()));
                return null;
            }
            return response.body();
        } catch (Exception e) {
            log.warn("{}接口调用失败：{}", provider.label(), e.getMessage());
            return null;
        }
    }

    private String toModelImageUrl(String url) {
        if (!url.startsWith("/uploads/")) {
            return url;
        }
        String name = url.substring("/uploads/".length());
        Path file = uploadRoot.resolve(name).normalize();
        if (!file.startsWith(uploadRoot) || !Files.exists(file)) {
            log.warn("本地图片不存在：{}", name);
            return url;
        }
        try {
            String mime = mimeOf(name);
            String base64 = Base64.getEncoder().encodeToString(Files.readAllBytes(file));
            return "data:" + mime + ";base64," + base64;
        } catch (Exception e) {
            log.warn("本地图片转Base64失败：{}", e.getMessage());
            return url;
        }
    }

    private String mimeOf(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".bmp")) return "image/bmp";
        return "image/jpeg";
    }

    private String endpoint(Provider provider, String path) {
        String base = provider.baseUrl();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/v1")) {
            return base + path;
        }
        return base + "/v1" + path;
    }

    private void warnIfPartial(Provider provider) {
        if (provider.endpointConfigured() && !provider.configured()) {
            log.warn("{}配置不完整，本次调用跳过：需要 base-url / api-key / model 三项齐全", provider.label());
        }
    }

    private static String pick(String specific, String fallback) {
        return present(specific) ? trim(specific) : trim(fallback);
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 300 ? text : text.substring(0, 300) + "…";
    }
}
