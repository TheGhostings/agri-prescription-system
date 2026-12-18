package com.example.agri.store;

import com.example.agri.dto.response.StatsVO;
import com.example.agri.entity.*;

import java.util.List;

public interface DataStore {
    SysUser findUserByUsername(String username);

    SysUser findUserById(Long id);

    Long saveUser(SysUser user);

    List<SysUser> allUsers();

    void updateUser(SysUser user);

    List<KbDocument> allDocuments();

    void saveChunks(List<KbChunk> chunks);

    PestRule findRule(String crop, String disease);

    Long saveSession(SymptomSession session);

    Long savePrescription(Prescription prescription);

    Prescription getPrescription(Long id);

    List<Prescription> listPrescriptionsByUser(Long userId);

    List<Prescription> allPrescriptions();

    void updatePrescription(Prescription prescription);

    Long saveTrace(ConsultationTrace trace);

    long countTraces();

    long countTracesByStatus(String status);

    Long saveAppointment(ExpertAppointment appointment);

    List<ExpertAppointment> listAppointmentsByUser(Long userId);

    List<ExpertAppointment> allAppointments();

    ExpertAppointment getAppointment(Long id);

    void updateAppointment(ExpertAppointment appointment);

    long countAppointments();

    long countAppointmentsByStatus(String status);

    long countHandoffs();

    Long saveAuditLog(AuditLog auditLog);

    List<AuditLog> allAuditLogs();

    StatsVO stats();
}
