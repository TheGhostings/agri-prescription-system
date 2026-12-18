package com.example.agri.store;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.agri.dto.response.StatsVO;
import com.example.agri.entity.*;
import com.example.agri.mapper.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Repository
@Profile("prod")
public class JdbcDataStore implements DataStore {
    private final SysUserMapper userMapper;
    private final KbDocumentMapper documentMapper;
    private final KbChunkMapper chunkMapper;
    private final PestRuleMapper ruleMapper;
    private final SymptomSessionMapper sessionMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final ConsultationTraceMapper traceMapper;
    private final ExpertAppointmentMapper appointmentMapper;
    private final AuditLogMapper auditLogMapper;

    public JdbcDataStore(SysUserMapper userMapper, KbDocumentMapper documentMapper,
                         KbChunkMapper chunkMapper, PestRuleMapper ruleMapper,
                         SymptomSessionMapper sessionMapper, PrescriptionMapper prescriptionMapper,
                         ConsultationTraceMapper traceMapper, ExpertAppointmentMapper appointmentMapper,
                         AuditLogMapper auditLogMapper) {
        this.userMapper = userMapper;
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.ruleMapper = ruleMapper;
        this.sessionMapper = sessionMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.traceMapper = traceMapper;
        this.appointmentMapper = appointmentMapper;
        this.auditLogMapper = auditLogMapper;
    }

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    @Override
    public SysUser findUserByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
    }

    @Override
    public SysUser findUserById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public Long saveUser(SysUser user) {
        user.setStatus(1);
        userMapper.insert(user);
        return user.getId();
    }

    @Override
    public List<SysUser> allUsers() {
        return userMapper.selectList(null);
    }

    @Override
    public void updateUser(SysUser user) {
        userMapper.updateById(user);
    }

    @Override
    public List<KbDocument> allDocuments() {
        return documentMapper.selectList(new LambdaQueryWrapper<KbDocument>().eq(KbDocument::getStatus, 1));
    }

    @Override
    public void saveChunks(List<KbChunk> chunks) {
        chunks.forEach(chunkMapper::insert);
    }

    @Override
    public PestRule findRule(String crop, String disease) {
        LambdaQueryWrapper<PestRule> q = new LambdaQueryWrapper<PestRule>().eq(PestRule::getCrop, crop);
        if (disease != null && !disease.isBlank()) {
            q.eq(PestRule::getDisease, disease);
        }
        return ruleMapper.selectList(q).stream().findFirst().orElse(null);
    }

    @Override
    public Long saveSession(SymptomSession session) {
        session.setCreateTime(now());
        sessionMapper.insert(session);
        return session.getId();
    }

    @Override
    public Long savePrescription(Prescription prescription) {
        prescription.setCreateTime(now());
        prescriptionMapper.insert(prescription);
        return prescription.getId();
    }

    @Override
    public Prescription getPrescription(Long id) {
        return prescriptionMapper.selectById(id);
    }

    @Override
    public List<Prescription> listPrescriptionsByUser(Long userId) {
        return prescriptionMapper.selectList(new LambdaQueryWrapper<Prescription>()
                .eq(Prescription::getUserId, userId)
                .orderByDesc(Prescription::getId));
    }

    @Override
    public List<Prescription> allPrescriptions() {
        return prescriptionMapper.selectList(null);
    }

    @Override
    public void updatePrescription(Prescription prescription) {
        prescriptionMapper.updateById(prescription);
    }

    @Override
    public Long saveTrace(ConsultationTrace trace) {
        trace.setCreateTime(now());
        traceMapper.insert(trace);
        return trace.getId();
    }

    @Override
    public long countTraces() {
        return traceMapper.selectCount(null);
    }

    @Override
    public long countTracesByStatus(String status) {
        return traceMapper.selectCount(new LambdaQueryWrapper<ConsultationTrace>()
                .eq(ConsultationTrace::getResultStatus, status));
    }

    @Override
    public Long saveAppointment(ExpertAppointment appointment) {
        appointment.setCreateTime(now());
        if (appointment.getStatus() == null || appointment.getStatus().isBlank()) {
            appointment.setStatus("CREATED");
        }
        if (appointment.getCalendarTrace() == null || appointment.getCalendarTrace().isBlank()) {
            appointment.setCalendarTrace("CAL-" + System.currentTimeMillis());
        }
        appointmentMapper.insert(appointment);
        return appointment.getId();
    }

    @Override
    public List<ExpertAppointment> listAppointmentsByUser(Long userId) {
        return appointmentMapper.selectList(new LambdaQueryWrapper<ExpertAppointment>()
                .eq(ExpertAppointment::getUserId, userId));
    }

    @Override
    public List<ExpertAppointment> allAppointments() {
        return appointmentMapper.selectList(null);
    }

    @Override
    public ExpertAppointment getAppointment(Long id) {
        return appointmentMapper.selectById(id);
    }

    @Override
    public void updateAppointment(ExpertAppointment appointment) {
        appointmentMapper.updateById(appointment);
    }

    @Override
    public long countAppointments() {
        return appointmentMapper.selectCount(null);
    }

    @Override
    public long countAppointmentsByStatus(String status) {
        return appointmentMapper.selectCount(new LambdaQueryWrapper<ExpertAppointment>()
                .eq(ExpertAppointment::getStatus, status));
    }

    @Override
    public long countHandoffs() {
        return appointmentMapper.selectList(null).stream()
                .filter(a -> (a.getCalendarTrace() != null && a.getCalendarTrace().startsWith("HANDOFF-"))
                        || (a.getTopic() != null && a.getTopic().startsWith("【自动转人工】")))
                .count();
    }

    @Override
    public Long saveAuditLog(AuditLog auditLog) {
        auditLogMapper.insert(auditLog);
        return auditLog.getId();
    }

    @Override
    public List<AuditLog> allAuditLogs() {
        return auditLogMapper.selectList(new LambdaQueryWrapper<AuditLog>()
                .orderByDesc(AuditLog::getId));
    }

    @Override
    public StatsVO stats() {
        long blocked = countTracesByStatus("BLOCKED");
        long pending = prescriptionMapper.selectCount(new LambdaQueryWrapper<Prescription>()
                .eq(Prescription::getStatus, "PENDING"));
        long documents = documentMapper.selectCount(null);
        return new StatsVO(countTraces(), prescriptionMapper.selectCount(null), blocked, pending,
                countAppointments(), documents, countHandoffs());
    }
}
