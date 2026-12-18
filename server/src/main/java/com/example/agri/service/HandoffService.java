package com.example.agri.service;

import com.example.agri.common.BusinessException;
import com.example.agri.dto.request.HandoffPrescriptionRequest;
import com.example.agri.dto.request.HandoffReplyRequest;
import com.example.agri.dto.response.HandoffDetailVO;
import com.example.agri.dto.response.HandoffMessageVO;
import com.example.agri.dto.response.HandoffTicketVO;
import com.example.agri.dto.response.PrescriptionVO;
import com.example.agri.entity.AuditLog;
import com.example.agri.entity.ExpertAppointment;
import com.example.agri.entity.Prescription;
import com.example.agri.entity.SysUser;
import com.example.agri.security.UserContext;
import com.example.agri.store.DataStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HandoffService {
    private final DataStore dataStore;
    private final AuditService auditService;
    private final PrescriptionService prescriptionService;
    private final ObjectMapper objectMapper;

    public HandoffService(DataStore dataStore, AuditService auditService,
                          PrescriptionService prescriptionService, ObjectMapper objectMapper) {
        this.dataStore = dataStore;
        this.auditService = auditService;
        this.prescriptionService = prescriptionService;
        this.objectMapper = objectMapper;
    }

    public List<HandoffTicketVO> list() {
        List<ExpertAppointment> source = staff()
                ? dataStore.allAppointments()
                : dataStore.listAppointmentsByUser(UserContext.userId());
        return source.stream()
                .filter(this::isHandoff)
                .map(a -> ticket(a.getId()))
                .sorted(Comparator.comparing(HandoffTicketVO::id, Comparator.reverseOrder()))
                .toList();
    }

    public HandoffDetailVO detail(Long id) {
        getAccessible(id);
        HandoffTicketVO ticket = ticket(id);
        return new HandoffDetailVO(ticket, messages(id));
    }

    public HandoffMessageVO reply(Long id, HandoffReplyRequest request) {
        ExpertAppointment appointment = getAccessible(id);
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty()) {
            throw new BusinessException(400, "回复内容不能为空");
        }
        if ("ESCALATED".equals(appointment.getStatus())) {
            appointment.setStatus("PROCESSING");
            dataStore.updateAppointment(appointment);
        }
        auditService.record("HANDOFF_REPLY", Map.of(
                "handoffId", id,
                "content", content,
                "senderRole", UserContext.role(),
                "senderName", senderName()
        ));
        return new HandoffMessageVO(null, id, "HANDOFF_REPLY", UserContext.role(),
                senderName(), content, now(), null);
    }

    public PrescriptionVO createPrescription(Long id, HandoffPrescriptionRequest request) {
        if (!staff()) {
            throw new BusinessException(403, "只有农技员或管理员可以从人工工单开具处方");
        }
        ExpertAppointment appointment = getAccessible(id);
        if (hasPrescription(id)) {
            throw new BusinessException(409, "该工单已开具处方，请勿重复开方");
        }

        Prescription p = new Prescription();
        p.setUserId(appointment.getUserId());
        p.setDiseaseName(request.diseaseName().trim());
        p.setStartCondition(pick(request.startCondition(), "农技员根据人工工单开方"));
        p.setAgentName(request.agentName().trim());
        p.setFormulation(str(request.formulation()));
        p.setConcentration(str(request.concentration()));
        p.setDosagePerMu(str(request.dosagePerMu()));
        p.setApplicationWindow(str(request.applicationWindow()));
        p.setPrecautions(pick(request.precautions(),
                "按农药标签使用，遵守安全间隔期；本处方由农技员人工复核后给出。"));
        p.setRagRefs("[\"人工工单\"]");
        p.setRuleHit("HANDOFF");
        p.setStatus("APPROVED");
        p.setReviewerId(UserContext.userId());
        p.setReviewerNote("人工工单开方");
        Long prescriptionId = dataStore.savePrescription(p);

        appointment.setStatus("RESOLVED");
        dataStore.updateAppointment(appointment);
        auditService.record("HANDOFF_PRESCRIPTION", Map.of(
                "handoffId", id,
                "prescriptionId", prescriptionId,
                "diseaseName", p.getDiseaseName(),
                "agentName", p.getAgentName(),
                "senderRole", UserContext.role(),
                "senderName", senderName()
        ));
        return prescriptionService.detail(prescriptionId);
    }

    private ExpertAppointment getAccessible(Long id) {
        ExpertAppointment appointment = dataStore.getAppointment(id);
        if (appointment == null || !isHandoff(appointment)) {
            throw new BusinessException(404, "人工工单不存在");
        }
        if (!staff() && !appointment.getUserId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权查看该人工工单");
        }
        return appointment;
    }

    private HandoffTicketVO ticket(Long id) {
        ExpertAppointment appointment = dataStore.getAppointment(id);
        Map<String, Object> create = findCreateDetail(id);
        Map<String, String> parsed = parseTopic(appointment.getTopic());
        String traceId = firstNonBlank(
                str(create.get("traceId")),
                parsed.get("trace"),
                appointment.getCalendarTrace() == null ? "" : appointment.getCalendarTrace());
        if (traceId.startsWith("HANDOFF-")) {
            traceId = traceId.substring("HANDOFF-".length());
        }
        SysUser farmer = dataStore.findUserById(appointment.getUserId());
        return new HandoffTicketVO(
                appointment.getId(),
                appointment.getUserId(),
                farmer == null ? "农户" : pick(farmer.getRealName(), farmer.getUsername()),
                traceId,
                appointment.getStatus(),
                firstNonBlank(str(create.get("reason")), parsed.get("原因"), "资料或规则不足，已转人工处理"),
                firstNonBlank(str(create.get("crop")), parsed.get("作物"), ""),
                firstNonBlank(str(create.get("disease")), parsed.get("病害"), ""),
                str(create.get("symptom")),
                appointment.getCalendarTrace(),
                appointment.getCreateTime(),
                messages(id).size()
        );
    }

    private List<HandoffMessageVO> messages(Long handoffId) {
        List<HandoffMessageVO> result = new ArrayList<>();
        dataStore.allAuditLogs().stream()
                .filter(log -> "HANDOFF_REPLY".equals(log.getOperation())
                        || "HANDOFF_PRESCRIPTION".equals(log.getOperation()))
                .sorted(Comparator.comparing(AuditLog::getId, Comparator.nullsLast(Long::compareTo)))
                .forEach(log -> {
                    Map<String, Object> detail = asMap(log.getDetail());
                    if (!sameId(detail.get("handoffId"), handoffId)) {
                        return;
                    }
                    String type = log.getOperation();
                    String content = "HANDOFF_PRESCRIPTION".equals(type)
                            ? "已开具处方：" + str(detail.get("diseaseName"))
                            + "，药剂：" + str(detail.get("agentName"))
                            : str(detail.get("content"));
                    result.add(new HandoffMessageVO(
                            log.getId(),
                            handoffId,
                            type,
                            firstNonBlank(str(detail.get("senderRole")), roleOf(log.getOperatorId())),
                            firstNonBlank(str(detail.get("senderName")), nameOf(log.getOperatorId())),
                            content,
                            log.getCreateTime(),
                            asLong(detail.get("prescriptionId"))
                    ));
                });
        return result;
    }

    private Map<String, Object> findCreateDetail(Long handoffId) {
        for (AuditLog log : dataStore.allAuditLogs()) {
            if (!"HANDOFF_CREATE".equals(log.getOperation())) {
                continue;
            }
            Map<String, Object> detail = asMap(log.getDetail());
            if (sameId(detail.get("handoffId"), handoffId)) {
                return detail;
            }
        }
        return Map.of();
    }

    private boolean hasPrescription(Long handoffId) {
        for (AuditLog log : dataStore.allAuditLogs()) {
            if (!"HANDOFF_PRESCRIPTION".equals(log.getOperation())) {
                continue;
            }
            Map<String, Object> detail = asMap(log.getDetail());
            if (sameId(detail.get("handoffId"), handoffId)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, String> parseTopic(String topic) {
        Map<String, String> result = new HashMap<>();
        if (topic == null || topic.isBlank()) {
            return result;
        }
        String body = topic;
        int marker = body.indexOf("】");
        if (marker >= 0) {
            body = body.substring(marker + 1);
        }
        for (String part : body.split("；")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                result.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
            }
        }
        return result;
    }

    private Map<String, Object> asMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }

    private boolean isHandoff(ExpertAppointment appointment) {
        String trace = appointment.getCalendarTrace() == null ? "" : appointment.getCalendarTrace();
        String topic = appointment.getTopic() == null ? "" : appointment.getTopic();
        return trace.startsWith("HANDOFF-") || topic.startsWith("【自动转人工】");
    }

    private boolean staff() {
        return UserContext.hasRole("AGRONOMIST", "ADMIN");
    }

    private String senderName() {
        SysUser user = dataStore.findUserById(UserContext.userId());
        return user == null ? UserContext.username() : firstNonBlank(user.getRealName(), user.getUsername());
    }

    private String roleOf(Long userId) {
        SysUser user = dataStore.findUserById(userId);
        return user == null ? "UNKNOWN" : user.getRoleCode();
    }

    private String nameOf(Long userId) {
        SysUser user = dataStore.findUserById(userId);
        return user == null ? "未知用户" : firstNonBlank(user.getRealName(), user.getUsername());
    }

    private boolean sameId(Object actual, Long expected) {
        return actual != null && expected != null && String.valueOf(actual).equals(String.valueOf(expected));
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private String str(String value) {
        return value == null ? "" : value.trim();
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String pick(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String firstNonBlank(String a, String b) {
        return firstNonBlank(a, b, "");
    }

    private String firstNonBlank(String a, String b, String fallback) {
        if (a != null && !a.isBlank()) {
            return a.trim();
        }
        if (b != null && !b.isBlank()) {
            return b.trim();
        }
        return fallback == null ? "" : fallback.trim();
    }

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
