package com.example.agri.service;

import com.example.agri.common.BusinessException;
import com.example.agri.common.TraceContext;
import com.example.agri.dto.request.ConsultRequest;
import com.example.agri.dto.request.ReviewRequest;
import com.example.agri.dto.response.*;
import com.example.agri.entity.*;
import com.example.agri.security.UserContext;
import com.example.agri.store.DataStore;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class PrescriptionService {
    private final DataStore dataStore;
    private final KnowledgeService knowledgeService;
    private final RuleEngineService ruleEngine;
    private final AiClientService aiClient;
    private final IndicatorParser indicatorParser;
    private final AuditService auditService;
    private final JsonMapper jsonMapper;

    public PrescriptionService(DataStore dataStore, KnowledgeService knowledgeService,
                               RuleEngineService ruleEngine, AiClientService aiClient,
                               IndicatorParser indicatorParser, AuditService auditService,
                               JsonMapper jsonMapper) {
        this.dataStore = dataStore;
        this.knowledgeService = knowledgeService;
        this.ruleEngine = ruleEngine;
        this.aiClient = aiClient;
        this.indicatorParser = indicatorParser;
        this.auditService = auditService;
        this.jsonMapper = jsonMapper;
    }

    public ConsultResponse consult(ConsultRequest request) {
        String traceId = TraceContext.get();

        String recognizedDisease = null;
        if (aiClient.enabled() && request.imageUrls() != null && !request.imageUrls().isEmpty()) {
            recognizedDisease = normalizeUnknown(aiClient.recognizeDisease(request.imageUrls()));
        }
        String disease = normalizeUnknown(request.diseaseGuess()) == null
                ? recognizedDisease : normalizeUnknown(request.diseaseGuess());
        String query = disease == null || disease.isBlank()
                ? (request.cropName() == null || request.cropName().isBlank()
                    ? request.symptomText()
                    : request.cropName() + " " + request.symptomText())
                : disease;

        SearchResponse search = knowledgeService.search(query, request.cropName());
        String degradeReason = search.degradeReason();
        if (aiClient.enabled() && request.imageUrls() != null && !request.imageUrls().isEmpty()
                && recognizedDisease == null) {
            degradeReason = mergeReason(degradeReason, "图片识别服务异常，已按文本信息处理");
        }

        IndicatorParser.Indicators indicators = indicatorParser.parse(
                request.leafLevel(), request.severityLevel(), request.symptomText());
        BigDecimal leafRate = request.leafRate() != null ? request.leafRate() : indicators.leafRate();
        BigDecimal diseaseIndex = request.diseaseIndex() != null ? request.diseaseIndex() : indicators.diseaseIndex();

        SymptomSession session = new SymptomSession();
        session.setUserId(UserContext.userId());
        session.setCrop(request.cropName());
        session.setDiseaseGuess(disease);
        session.setSymptomText(request.symptomText());
        session.setImageUrls(json(request.imageUrls()));
        session.setLeafRate(leafRate);
        session.setDiseaseIndex(diseaseIndex);
        session.setInputType(request.inputType());
        Long sessionId = dataStore.saveSession(session);

        RuleEngineService.Decision decision = ruleEngine.evaluate(
                request.cropName(), disease, leafRate, diseaseIndex,
                search.hits(), request.symptomText());

        ConsultResponse response;
        if (search.hits().isEmpty()) {
            response = blocked(traceId, "资料未覆盖，无法给出可靠防治结论。", request, disease,
                    search, degradeReason);
        } else if ("BLOCKED".equals(decision.action())) {
            response = blocked(traceId, decision.reason(), request, disease, search, degradeReason);
        } else {
            response = prescribed(traceId, sessionId, search, degradeReason, decision);
        }

        ConsultationTrace trace = new ConsultationTrace();
        trace.setTraceId(traceId);
        trace.setUserId(UserContext.userId());
        trace.setSessionId(sessionId);
        trace.setRequestPayload(json(request));
        trace.setResponsePayload(json(response));
        trace.setRuleHit(json(decision));
        trace.setResultStatus(response.status());
        trace.setDegraded(response.degraded() ? 1 : 0);
        trace.setDegradeReason(response.degradeReason());
        dataStore.saveTrace(trace);
        return response;
    }

    private ConsultResponse blocked(String traceId, String reason, ConsultRequest request,
                                    String disease, SearchResponse search, String degradeReason) {
        HandoffVO handoff = createHandoff(traceId, request, disease, reason);
        return new ConsultResponse(traceId, "BLOCKED", reason, null, search.hits(),
                search.degraded(), degradeReason, null, hint(), handoff);
    }

    private HandoffVO createHandoff(String traceId, ConsultRequest request, String disease, String reason) {
        ExpertAppointment appointment = new ExpertAppointment();
        appointment.setUserId(UserContext.userId());
        appointment.setExpertName("农技员");
        appointment.setAppointmentTime("待协商");
        String crop = request.cropName() == null ? "" : request.cropName().trim();
        String symptom = request.symptomText() == null ? "" : request.symptomText().trim();
        String diseaseText = disease == null || disease.isBlank() ? "未明确" : disease;
        appointment.setTopic(excerpt("【自动转人工】trace=" + traceId
                + "；作物=" + crop
                + "；病害=" + diseaseText
                + "；症状=" + excerpt(symptom, 80)
                + "；原因=" + reason, 240));
        appointment.setCalendarTrace("HANDOFF-" + traceId);
        appointment.setStatus("ESCALATED");
        Long id = dataStore.saveAppointment(appointment);
        auditService.record("HANDOFF_CREATE", java.util.Map.of(
                "handoffId", id,
                "traceId", traceId,
                "reason", reason,
                "crop", crop,
                "disease", diseaseText,
                "symptom", symptom
        ));
        return new HandoffVO(id, traceId, "ESCALATED", reason, appointment.getCalendarTrace());
    }

    private static String excerpt(String text, int max) {
        return text == null ? "" : (text.length() <= max ? text : text.substring(0, max));
    }

    private ConsultResponse prescribed(String traceId, Long sessionId,
                                       SearchResponse search, String degradeReason,
                                       RuleEngineService.Decision decision) {
        PestRule rule = decision.rule();
        List<String> ragRefs = new ArrayList<>();
        for (KnowledgeHitVO hit : search.hits()) {
            ragRefs.add("【" + hit.docNo() + "】" + hit.title() + "：" + hit.quote());
        }
        RuleHitVO ruleHit = new RuleHitVO(rule.getId(), "PRESCRIBE", rule.getRiskLevel(),
                rule.getStartCondition(), null);

        Prescription p = new Prescription();
        p.setSessionId(sessionId);
        p.setUserId(UserContext.userId());
        p.setDiseaseName(rule.getDisease());
        p.setStartCondition(rule.getStartCondition());
        p.setAgentName(rule.getAgentName());
        p.setFormulation(rule.getFormulation());
        p.setConcentration(rule.getConcentration());
        p.setDosagePerMu(rule.getDosagePerMu());
        p.setApplicationWindow(rule.getApplicationWindow());
        p.setPrecautions(rule.getPrecautions());
        p.setRagRefs(json(ragRefs));
        p.setRuleHit(json(ruleHit));
        p.setStatus("PRESCRIBED");
        Long id = dataStore.savePrescription(p);

        PrescriptionVO vo = toVO(dataStore.getPrescription(id));
        String aiExplanation = null;
        String finalDegradeReason = degradeReason;
        boolean degraded = search.degraded();
        if (aiClient.enabled()) {
            aiExplanation = aiClient.explainPrescription(vo, search.hits());
            if (aiExplanation == null) {
                degraded = true;
                finalDegradeReason = mergeReason(finalDegradeReason, "AI解释服务异常，已返回规则生成的处方");
            }
        }
        return new ConsultResponse(traceId, "PRESCRIBED", null, vo, search.hits(),
                degraded, finalDegradeReason, aiExplanation, hint(), null);
    }

    public List<PrescriptionVO> mine() {
        return dataStore.listPrescriptionsByUser(UserContext.userId()).stream().map(this::toVO).toList();
    }

    public PrescriptionVO detail(Long id) {
        Prescription p = dataStore.getPrescription(id);
        if (p == null) {
            throw new BusinessException(404, "处方不存在");
        }
        if (!UserContext.hasRole("ADMIN", "AGRONOMIST") && !p.getUserId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权查看该处方");
        }
        return toVO(p);
    }

    public PrescriptionVO review(Long id, ReviewRequest request) {
        Prescription p = dataStore.getPrescription(id);
        if (p == null) {
            throw new BusinessException(404, "处方不存在");
        }
        p.setStatus(request.status());
        p.setReviewerId(UserContext.userId());
        p.setReviewerNote(request.reviewerNote());
        dataStore.updatePrescription(p);
        auditService.record("PRESCRIPTION_REVIEW", java.util.Map.of(
                "prescriptionId", id,
                "status", request.status(),
                "note", request.reviewerNote() == null ? "" : request.reviewerNote()
        ));
        return toVO(p);
    }

    public StatsVO stats() {
        return dataStore.stats();
    }

    public byte[] exportPrescriptionsCsv() {
        List<String> lines = new ArrayList<>();
        lines.add("处方ID,会话ID,用户ID,病害名,启动指标,药剂,剂型,浓度,亩用量,施药窗口,注意事项,状态,复核人,复核意见,创建时间");
        for (Prescription p : dataStore.allPrescriptions()) {
            lines.add(String.join(",",
                    csv(p.getId()), csv(p.getSessionId()), csv(p.getUserId()), csv(p.getDiseaseName()),
                    csv(p.getStartCondition()), csv(p.getAgentName()), csv(p.getFormulation()),
                    csv(p.getConcentration()), csv(p.getDosagePerMu()), csv(p.getApplicationWindow()),
                    csv(p.getPrecautions()), csv(p.getStatus()), csv(p.getReviewerId()),
                    csv(p.getReviewerNote()), csv(p.getCreateTime())));
        }
        return ("\uFEFF" + String.join("\r\n", lines)).getBytes(StandardCharsets.UTF_8);
    }

    private static String csv(Object value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.toString().replace("\"", "\"\"") + "\"";
    }

    private PrescriptionVO toVO(Prescription p) {
        return new PrescriptionVO(
                p.getId(), p.getDiseaseName(), p.getStartCondition(), p.getAgentName(), p.getFormulation(),
                p.getConcentration(), p.getDosagePerMu(), p.getApplicationWindow(), p.getPrecautions(),
                parseList(p.getRagRefs()), parse(p.getRuleHit(), RuleHitVO.class),
                p.getStatus(), p.getReviewerNote(), p.getCreateTime()
        );
    }

    private String mergeReason(String current, String added) {
        if (current == null || current.isBlank()) {
            return added;
        }
        return current + "；" + added;
    }

    private static String normalizeUnknown(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        return isUnknownValue(text) ? null : text;
    }

    private static boolean isUnknownValue(String text) {
        return text.equals("无") || text.equals("没有") || text.equals("不清楚")
                || text.equals("未知") || text.equals("不确定") || text.equals("不知道");
    }

    private String hint() {
        return "结论由AI辅助生成，仅供农技参考，实际用药请遵当地农技部门指导。";
    }

    private String json(Object value) {
        try {
            return jsonMapper.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> parseList(String json) {
        if (json == null) {
            return List.of();
        }
        try {
            return jsonMapper.readValue(json, List.class);
        } catch (JacksonException e) {
            return List.of();
        }
    }

    private <T> T parse(String json, Class<T> type) {
        if (json == null) {
            return null;
        }
        try {
            return jsonMapper.readValue(json, type);
        } catch (JacksonException e) {
            return null;
        }
    }
}
