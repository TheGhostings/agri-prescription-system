package com.example.agri.store;

import com.example.agri.entity.AuditLog;
import com.example.agri.entity.ConsultationTrace;
import com.example.agri.entity.ExpertAppointment;
import com.example.agri.entity.Prescription;
import com.example.agri.entity.SysUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalDataStorePersistenceTest {

    @Test
    void dataSurvivesRestart(@TempDir Path tempDir) {
        Path storePath = tempDir.resolve("nested").resolve("local-store.json");
        ObjectMapper objectMapper = new ObjectMapper();

        LocalDataStore first = new LocalDataStore(objectMapper, storePath);

        SysUser user = new SysUser();
        user.setUsername("persist_user");
        user.setRealName("持久化用户");
        user.setPasswordHash("hash");
        user.setRoleCode("FARMER");
        user.setStatus(1);
        Long userId = first.saveUser(user);

        ConsultationTrace trace = new ConsultationTrace();
        trace.setTraceId("T-PERSIST-001");
        trace.setUserId(userId);
        trace.setResultStatus("BLOCKED");
        first.saveTrace(trace);

        ExpertAppointment appointment = new ExpertAppointment();
        appointment.setUserId(userId);
        appointment.setStatus("ESCALATED");
        appointment.setCalendarTrace("HANDOFF-T-PERSIST-001");
        appointment.setTopic("【自动转人工】trace=T-PERSIST-001；作物=高粱；病害=高粱丝黑穗病");
        Long handoffId = first.saveAppointment(appointment);

        AuditLog audit = new AuditLog();
        audit.setOperation("HANDOFF_CREATE");
        audit.setDetail("{\"handoffId\":" + handoffId + ",\"reason\":\"测试\"}");
        first.saveAuditLog(audit);

        Prescription prescription = new Prescription();
        prescription.setUserId(userId);
        prescription.setDiseaseName("高粱丝黑穗病");
        prescription.setAgentName("戊唑醇");
        prescription.setStatus("APPROVED");
        Long prescriptionId = first.savePrescription(prescription);

        LocalDataStore second = new LocalDataStore(new ObjectMapper(), storePath);

        assertNotNull(second.findUserByUsername("persist_user"));
        assertEquals(1, second.countTracesByStatus("BLOCKED"));
        assertEquals(1, second.countHandoffs());
        assertNotNull(second.getAppointment(handoffId));
        assertEquals("ESCALATED", second.getAppointment(handoffId).getStatus());
        assertTrue(second.allAuditLogs().stream()
                .anyMatch(log -> "HANDOFF_CREATE".equals(log.getOperation())));
        assertEquals(1, second.listPrescriptionsByUser(userId).size());
        assertEquals("APPROVED", second.getPrescription(prescriptionId).getStatus());

        AuditLog next = new AuditLog();
        next.setOperation("HANDOFF_REPLY");
        next.setDetail("{}");
        second.saveAuditLog(next);
        assertTrue(next.getId() > audit.getId());
    }
}
