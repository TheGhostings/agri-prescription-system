package com.example.agri.service;

import com.example.agri.entity.Prescription;
import com.example.agri.store.DataStore;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CsvExportTest {

    @Test
    void exportContainsEightPrescriptionFields() {
        DataStore dataStore = mock(DataStore.class);
        Prescription p = new Prescription();
        p.setId(1L);
        p.setDiseaseName("玉米大斑病");
        p.setStartCondition("病叶率达到5%");
        p.setAgentName("吡唑醚菌酯");
        p.setFormulation("25%悬浮剂");
        p.setConcentration("1500倍液");
        p.setDosagePerMu("30-40毫升/亩");
        p.setApplicationWindow("发病初期");
        p.setPrecautions("遵守安全间隔期【资料1】");
        p.setStatus("PRESCRIBED");
        when(dataStore.allPrescriptions()).thenReturn(List.of(p));

        PrescriptionService service = new PrescriptionService(
                dataStore,
                mock(KnowledgeService.class),
                mock(RuleEngineService.class),
                mock(AiClientService.class),
                mock(IndicatorParser.class),
                mock(AuditService.class),
                mock(JsonMapper.class));

        String csv = new String(service.exportPrescriptionsCsv(), StandardCharsets.UTF_8);

        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("病害名"));
        assertTrue(csv.contains("亩用量"));
        assertTrue(csv.contains("吡唑醚菌酯"));
        assertTrue(csv.contains("遵守安全间隔期【资料1】"));
    }
}
