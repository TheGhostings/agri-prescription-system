package com.example.agri.store;

import com.example.agri.dto.response.StatsVO;
import com.example.agri.entity.*;
import com.example.agri.security.PasswordUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
@Profile("local")
public class LocalDataStore implements DataStore {
    private final AtomicLong seq = new AtomicLong(1000);
    private final Map<String, SysUser> users = new ConcurrentHashMap<>();
    private final List<KbDocument> documents = new ArrayList<>();
    private final List<KbChunk> chunks = new ArrayList<>();
    private final List<PestRule> rules = new ArrayList<>();
    private final List<SymptomSession> sessions = new ArrayList<>();
    private final List<Prescription> prescriptions = new ArrayList<>();
    private final List<ConsultationTrace> traces = new ArrayList<>();
    private final List<ExpertAppointment> appointments = new ArrayList<>();

    public LocalDataStore(ObjectMapper objectMapper) {
        seedUsers();
        seedDocuments(objectMapper);
        seedRules();
    }

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private void seedUsers() {
        users.put("farmer", user(1L, "farmer", "农户1", "FARMER", "123456"));
        users.put("agronomist", user(2L, "agronomist", "农技员1", "AGRONOMIST", "123456"));
        users.put("admin", user(3L, "admin", "管理员", "ADMIN", "123456"));
    }

    private SysUser user(Long id, String username, String realName, String role, String password) {
        SysUser u = new SysUser();
        u.setId(id);
        u.setUsername(username);
        u.setRealName(realName);
        u.setRoleCode(role);
        u.setPasswordHash(PasswordUtil.hash(password));
        u.setStatus(1);
        return u;
    }

    private void seedDocuments(ObjectMapper objectMapper) {
        try (InputStream in = new ClassPathResource("kb/official-kb.json").getInputStream()) {
            List<KbDocument> official = objectMapper.readValue(in, new TypeReference<List<KbDocument>>() {
            });
            documents.addAll(official);
        } catch (Exception e) {
            throw new IllegalStateException("加载官方知识库失败：kb/official-kb.json", e);
        }
    }

    private void seedRules() {
        rules.add(rule(1L, "玉米大斑病", 5, 12, "资料1"));
        rules.add(rule(2L, "玉米小斑病", 6, 14, "资料2"));
        rules.add(rule(3L, "玉米锈病", 4, 10, "资料3"));
    }

    private PestRule rule(Long id, String disease, int leafRate, int diseaseIndex, String source) {
        PestRule r = new PestRule();
        r.setId(id);
        r.setCrop("玉米");
        r.setDisease(disease);
        r.setMinLeafRate(BigDecimal.valueOf(leafRate));
        r.setMinDiseaseIndex(BigDecimal.valueOf(diseaseIndex));
        r.setRiskLevel("MEDIUM");
        r.setAction("PRESCRIBE");
        r.setStartCondition("病叶率达到" + leafRate + "%或病情指数达到" + diseaseIndex);
        r.setAgentName("吡唑醚菌酯");
        r.setFormulation("25%悬浮剂");
        r.setConcentration("1500倍液");
        r.setDosagePerMu("30-40毫升/亩");
        r.setApplicationWindow("发病初期、晴暖无雨时段");
        r.setPrecautions("轮换用药，遵守安全间隔期，施药后观察防治效果【" + source + "】");
        r.setDocumentId(id);
        return r;
    }

    @Override
    public SysUser findUserByUsername(String username) {
        return users.get(username);
    }

    @Override
    public SysUser findUserById(Long id) {
        return users.values().stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
    }

    @Override
    public List<KbDocument> allDocuments() {
        return List.copyOf(documents);
    }

    @Override
    public void saveChunks(List<KbChunk> list) {
        synchronized (chunks) {
            for (KbChunk c : list) {
                if (c.getId() == null) {
                    c.setId(seq.incrementAndGet());
                }
                chunks.add(c);
            }
        }
    }

    @Override
    public PestRule findRule(String crop, String disease) {
        return rules.stream()
                .filter(r -> r.getCrop().equals(crop))
                .filter(r -> disease == null || disease.isBlank() || r.getDisease().equals(disease))
                .findFirst()
                .orElse(null);
    }

    @Override
    public Long saveSession(SymptomSession session) {
        session.setId(seq.incrementAndGet());
        session.setCreateTime(now());
        synchronized (sessions) {
            sessions.add(session);
        }
        return session.getId();
    }

    @Override
    public Long savePrescription(Prescription prescription) {
        prescription.setId(seq.incrementAndGet());
        prescription.setCreateTime(now());
        synchronized (prescriptions) {
            prescriptions.add(prescription);
        }
        return prescription.getId();
    }

    @Override
    public Prescription getPrescription(Long id) {
        return prescriptions.stream().filter(p -> p.getId().equals(id)).findFirst().orElse(null);
    }

    @Override
    public List<Prescription> listPrescriptionsByUser(Long userId) {
        return prescriptions.stream()
                .filter(p -> p.getUserId().equals(userId))
                .sorted(Comparator.comparing(Prescription::getId).reversed())
                .toList();
    }

    @Override
    public List<Prescription> allPrescriptions() {
        return List.copyOf(prescriptions);
    }

    @Override
    public void updatePrescription(Prescription prescription) {
        // 本地内存对象已是同一引用，无需额外处理
    }

    @Override
    public Long saveTrace(ConsultationTrace trace) {
        trace.setId(seq.incrementAndGet());
        trace.setCreateTime(now());
        synchronized (traces) {
            traces.add(trace);
        }
        return trace.getId();
    }

    @Override
    public long countTraces() {
        return traces.size();
    }

    @Override
    public Long saveAppointment(ExpertAppointment appointment) {
        appointment.setId(seq.incrementAndGet());
        appointment.setCreateTime(now());
        appointment.setStatus("CREATED");
        appointment.setCalendarTrace("LOCAL-CAL-" + appointment.getId());
        synchronized (appointments) {
            appointments.add(appointment);
        }
        return appointment.getId();
    }

    @Override
    public List<ExpertAppointment> listAppointmentsByUser(Long userId) {
        return appointments.stream().filter(a -> a.getUserId().equals(userId)).toList();
    }

    @Override
    public long countAppointments() {
        return appointments.size();
    }

    @Override
    public StatsVO stats() {
        long blocked = prescriptions.stream().filter(p -> "BLOCKED".equals(p.getStatus())).count();
        long pending = prescriptions.stream().filter(p -> "PENDING".equals(p.getStatus())).count();
        return new StatsVO(countTraces(), prescriptions.size(), blocked, pending,
                countAppointments(), documents.size());
    }
}
