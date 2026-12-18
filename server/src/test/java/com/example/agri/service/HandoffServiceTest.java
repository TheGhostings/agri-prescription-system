package com.example.agri.service;

import com.example.agri.common.BusinessException;
import com.example.agri.dto.request.HandoffPrescriptionRequest;
import com.example.agri.dto.request.HandoffReplyRequest;
import com.example.agri.dto.response.PrescriptionVO;
import com.example.agri.entity.ExpertAppointment;
import com.example.agri.entity.Prescription;
import com.example.agri.entity.SysUser;
import com.example.agri.security.UserContext;
import com.example.agri.store.DataStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HandoffServiceTest {

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void farmerCannotReadOthersHandoff() {
        DataStore dataStore = mock(DataStore.class);
        when(dataStore.getAppointment(1L)).thenReturn(handoff(10L));
        UserContext.set(99L, "farmer2", "FARMER");

        HandoffService service = service(dataStore);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.detail(1L));
        assertEquals(403, exception.code());
    }

    @Test
    void agronomistCanReplyAndCreateApprovedPrescription() {
        DataStore dataStore = mock(DataStore.class);
        AuditService auditService = mock(AuditService.class);
        PrescriptionService prescriptionService = mock(PrescriptionService.class);

        ExpertAppointment appointment = handoff(10L);
        when(dataStore.getAppointment(1L)).thenReturn(appointment);
        when(dataStore.allAuditLogs()).thenReturn(List.of());
        when(dataStore.findUserById(2L)).thenReturn(agronomist());
        when(dataStore.savePrescription(any(Prescription.class))).thenAnswer(invocation -> {
            Prescription p = invocation.getArgument(0);
            p.setId(2001L);
            return 2001L;
        });
        when(prescriptionService.detail(2001L)).thenReturn(new PrescriptionVO(
                2001L, "高粱丝黑穗病", "人工工单开方", "戊唑醇", "", "", "", "", "",
                List.of(), null, "APPROVED", "人工工单开方", "2026-12-11 10:00:00"));

        UserContext.set(2L, "agronomist", "AGRONOMIST");
        HandoffService service = new HandoffService(dataStore, auditService,
                prescriptionService, new ObjectMapper());

        service.reply(1L, new HandoffReplyRequest("已收到，建议播前进行种子处理"));
        assertEquals("PROCESSING", appointment.getStatus());

        PrescriptionVO vo = service.createPrescription(1L, new HandoffPrescriptionRequest(
                "高粱丝黑穗病", "戊唑醇", "25%悬浮剂", "1500倍液", "30毫升/亩",
                "播前种子处理", "遵守安全间隔期", "人工工单开方"));

        assertEquals(2001L, vo.id());
        assertEquals("APPROVED", vo.status());
        assertEquals("RESOLVED", appointment.getStatus());

        ArgumentCaptor<Prescription> captor = ArgumentCaptor.forClass(Prescription.class);
        verify(dataStore).savePrescription(captor.capture());
        Prescription saved = captor.getValue();
        assertEquals(10L, saved.getUserId());
        assertEquals("戊唑醇", saved.getAgentName());
        assertEquals("APPROVED", saved.getStatus());
        assertEquals(2L, saved.getReviewerId());

        verify(dataStore, atLeastOnce()).updateAppointment(appointment);
        verify(auditService).record(eq("HANDOFF_REPLY"), any());
        verify(auditService).record(eq("HANDOFF_PRESCRIPTION"), any());
    }

    @Test
    void farmerCannotCreatePrescription() {
        DataStore dataStore = mock(DataStore.class);
        when(dataStore.getAppointment(1L)).thenReturn(handoff(10L));
        UserContext.set(10L, "farmer", "FARMER");

        HandoffService service = service(dataStore);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createPrescription(1L, new HandoffPrescriptionRequest(
                        "高粱丝黑穗病", "戊唑醇", "", "", "", "", "", "")));
        assertEquals(403, exception.code());
    }

    private HandoffService service(DataStore dataStore) {
        return new HandoffService(dataStore, mock(AuditService.class),
                mock(PrescriptionService.class), new ObjectMapper());
    }

    private ExpertAppointment handoff(Long userId) {
        ExpertAppointment appointment = new ExpertAppointment();
        appointment.setId(1L);
        appointment.setUserId(userId);
        appointment.setStatus("ESCALATED");
        appointment.setCalendarTrace("HANDOFF-TEST-001");
        appointment.setTopic("【自动转人工】trace=TEST-001；作物=高粱；病害=高粱丝黑穗病");
        return appointment;
    }

    private SysUser agronomist() {
        SysUser user = new SysUser();
        user.setId(2L);
        user.setUsername("agronomist");
        user.setRealName("农技员1");
        user.setRoleCode("AGRONOMIST");
        user.setStatus(1);
        return user;
    }
}
