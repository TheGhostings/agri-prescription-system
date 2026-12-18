package com.example.agri.store;

import com.example.agri.common.BusinessException;
import com.example.agri.dto.response.StatsVO;
import com.example.agri.entity.*;
import com.example.agri.security.PasswordUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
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
    private static final Path DEFAULT_STORE_PATH = Paths.get("data", "local-store.json");

    private final ObjectMapper objectMapper;
    private final Path storePath;
    private final AtomicLong seq = new AtomicLong(1000);
    private final Map<String, SysUser> users = new ConcurrentHashMap<>();
    private final List<KbDocument> documents = new ArrayList<>();
    private final List<KbChunk> chunks = new ArrayList<>();
    private final List<PestRule> rules = new ArrayList<>();
    private final List<SymptomSession> sessions = new ArrayList<>();
    private final List<Prescription> prescriptions = new ArrayList<>();
    private final List<ConsultationTrace> traces = new ArrayList<>();
    private final List<ExpertAppointment> appointments = new ArrayList<>();
    private final List<AuditLog> auditLogs = new ArrayList<>();

    @Autowired
    public LocalDataStore(ObjectMapper objectMapper) {
        this(objectMapper, DEFAULT_STORE_PATH);
    }

    public LocalDataStore(ObjectMapper objectMapper, Path storePath) {
        this.objectMapper = objectMapper;
        this.storePath = storePath;
        seedUsers();
        seedDocuments(objectMapper);
        seedRules();
        loadSnapshot();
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

    private void loadSnapshot() {
        if (!Files.exists(storePath)) {
            return;
        }
        try {
            LocalSnapshot snapshot = objectMapper.readValue(storePath.toFile(), LocalSnapshot.class);
            if (snapshot == null) {
                return;
            }
            if (snapshot.users != null && !snapshot.users.isEmpty()) {
                users.clear();
                for (SysUser user : snapshot.users) {
                    if (user != null && user.getUsername() != null && !user.getUsername().isBlank()) {
                        users.put(user.getUsername(), user);
                    }
                }
            }
            sessions.clear();
            sessions.addAll(safeList(snapshot.sessions));
            prescriptions.clear();
            prescriptions.addAll(safeList(snapshot.prescriptions));
            traces.clear();
            traces.addAll(safeList(snapshot.traces));
            appointments.clear();
            appointments.addAll(safeList(snapshot.appointments));
            auditLogs.clear();
            auditLogs.addAll(safeList(snapshot.auditLogs));
            seq.set(Math.max(1000L, Math.max(snapshot.sequence, maxId() + 1)));
        } catch (Exception e) {
            throw new IllegalStateException("加载本地演示数据失败：" + storePath, e);
        }
    }

    private synchronized void persist() {
        try {
            LocalSnapshot snapshot = new LocalSnapshot();
            snapshot.users = new ArrayList<>(users.values());
            snapshot.sessions = new ArrayList<>(sessions);
            snapshot.prescriptions = new ArrayList<>(prescriptions);
            snapshot.traces = new ArrayList<>(traces);
            snapshot.appointments = new ArrayList<>(appointments);
            snapshot.auditLogs = new ArrayList<>(auditLogs);
            snapshot.sequence = seq.get();
            Path parent = storePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = storePath.resolveSibling(storePath.getFileName().toString() + ".tmp");
            Files.writeString(temp, objectMapper.writeValueAsString(snapshot), StandardCharsets.UTF_8);
            Files.move(temp, storePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            throw new IllegalStateException("保存本地演示数据失败：" + storePath, e);
        }
    }

    private long maxId() {
        long max = 1000L;
        for (SysUser user : users.values()) {
            max = maxId(user.getId(), max);
        }
        for (Prescription prescription : prescriptions) {
            max = maxId(prescription.getId(), max);
        }
        for (ConsultationTrace trace : traces) {
            max = maxId(trace.getId(), max);
        }
        for (ExpertAppointment appointment : appointments) {
            max = maxId(appointment.getId(), max);
        }
        for (AuditLog auditLog : auditLogs) {
            max = maxId(auditLog.getId(), max);
        }
        return max;
    }

    private long maxId(Long id, long current) {
        return id == null ? current : Math.max(current, id);
    }

    private <T> List<T> safeList(List<T> value) {
        return value == null ? new ArrayList<>() : new ArrayList<>(value);
    }

    public static class LocalSnapshot {
        public List<SysUser> users = new ArrayList<>();
        public List<SymptomSession> sessions = new ArrayList<>();
        public List<Prescription> prescriptions = new ArrayList<>();
        public List<ConsultationTrace> traces = new ArrayList<>();
        public List<ExpertAppointment> appointments = new ArrayList<>();
        public List<AuditLog> auditLogs = new ArrayList<>();
        public long sequence = 1000L;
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
    public Long saveUser(SysUser user) {
        if (users.containsKey(user.getUsername())) {
            throw new BusinessException(409, "用户名已存在");
        }
        user.setId(seq.incrementAndGet());
        user.setStatus(1);
        users.put(user.getUsername(), user);
        persist();
        return user.getId();
    }

    @Override
    public List<SysUser> allUsers() {
        return List.copyOf(users.values());
    }

    @Override
    public void updateUser(SysUser user) {
        users.put(user.getUsername(), user);
        persist();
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
        persist();
        return session.getId();
    }

    @Override
    public Long savePrescription(Prescription prescription) {
        prescription.setId(seq.incrementAndGet());
        prescription.setCreateTime(now());
        synchronized (prescriptions) {
            prescriptions.add(prescription);
        }
        persist();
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
        persist();
    }

    @Override
    public Long saveTrace(ConsultationTrace trace) {
        trace.setId(seq.incrementAndGet());
        trace.setCreateTime(now());
        synchronized (traces) {
            traces.add(trace);
        }
        persist();
        return trace.getId();
    }

    @Override
    public long countTraces() {
        return traces.size();
    }

    @Override
    public long countTracesByStatus(String status) {
        return traces.stream().filter(t -> status.equals(t.getResultStatus())).count();
    }

    @Override
    public Long saveAppointment(ExpertAppointment appointment) {
        appointment.setId(seq.incrementAndGet());
        appointment.setCreateTime(now());
        if (appointment.getStatus() == null || appointment.getStatus().isBlank()) {
            appointment.setStatus("CREATED");
        }
        if (appointment.getCalendarTrace() == null || appointment.getCalendarTrace().isBlank()) {
            appointment.setCalendarTrace("LOCAL-CAL-" + appointment.getId());
        }
        synchronized (appointments) {
            appointments.add(appointment);
        }
        persist();
        return appointment.getId();
    }

    @Override
    public List<ExpertAppointment> listAppointmentsByUser(Long userId) {
        return appointments.stream().filter(a -> a.getUserId().equals(userId)).toList();
    }

    @Override
    public List<ExpertAppointment> allAppointments() {
        return List.copyOf(appointments);
    }

    @Override
    public ExpertAppointment getAppointment(Long id) {
        return appointments.stream().filter(a -> a.getId().equals(id)).findFirst().orElse(null);
    }

    @Override
    public void updateAppointment(ExpertAppointment appointment) {
        persist();
    }

    @Override
    public long countAppointments() {
        return appointments.size();
    }

    @Override
    public long countAppointmentsByStatus(String status) {
        return appointments.stream().filter(a -> status.equals(a.getStatus())).count();
    }

    @Override
    public long countHandoffs() {
        return appointments.stream()
                .filter(a -> (a.getCalendarTrace() != null && a.getCalendarTrace().startsWith("HANDOFF-"))
                        || (a.getTopic() != null && a.getTopic().startsWith("【自动转人工】")))
                .count();
    }

    @Override
    public Long saveAuditLog(AuditLog auditLog) {
        auditLog.setId(seq.incrementAndGet());
        synchronized (auditLogs) {
            auditLogs.add(auditLog);
        }
        persist();
        return auditLog.getId();
    }

    @Override
    public List<AuditLog> allAuditLogs() {
        return List.copyOf(auditLogs);
    }

    @Override
    public StatsVO stats() {
        long blocked = countTracesByStatus("BLOCKED");
        long pending = prescriptions.stream().filter(p -> "PENDING".equals(p.getStatus())).count();
        return new StatsVO(countTraces(), prescriptions.size(), blocked, pending,
                countAppointments(), documents.size(), countHandoffs());
    }
}
