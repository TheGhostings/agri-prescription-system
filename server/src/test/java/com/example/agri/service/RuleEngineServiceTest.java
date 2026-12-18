package com.example.agri.service;

import com.example.agri.dto.response.KnowledgeHitVO;
import com.example.agri.entity.PestRule;
import com.example.agri.store.DataStore;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RuleEngineServiceTest {

    @Test
    void thresholdReachedThenPrescribe() {
        DataStore dataStore = mock(DataStore.class);
        DocumentRuleService documentRuleService = mock(DocumentRuleService.class);
        when(dataStore.findRule("玉米", "玉米大斑病")).thenReturn(rule());

        RuleEngineService engine = new RuleEngineService(dataStore, documentRuleService);
        RuleEngineService.Decision decision = engine.evaluate(
                "玉米", "玉米大斑病", BigDecimal.valueOf(5), BigDecimal.valueOf(2));

        assertEquals("PRESCRIBE", decision.action());
        verify(documentRuleService, never()).build(anyString(), anyString(), anyList(), anyString());
    }

    @Test
    void belowThresholdThenBlock() {
        DataStore dataStore = mock(DataStore.class);
        DocumentRuleService documentRuleService = mock(DocumentRuleService.class);
        when(dataStore.findRule("玉米", "玉米大斑病")).thenReturn(rule());

        RuleEngineService engine = new RuleEngineService(dataStore, documentRuleService);
        RuleEngineService.Decision decision = engine.evaluate(
                "玉米", "玉米大斑病", BigDecimal.valueOf(4), BigDecimal.valueOf(11));

        assertEquals("BLOCKED", decision.action());
    }

    @Test
    void missingBothIndicatorsThenBlock() {
        DataStore dataStore = mock(DataStore.class);
        DocumentRuleService documentRuleService = mock(DocumentRuleService.class);
        when(dataStore.findRule("玉米", "玉米大斑病")).thenReturn(rule());

        RuleEngineService engine = new RuleEngineService(dataStore, documentRuleService);
        RuleEngineService.Decision decision = engine.evaluate(
                "玉米", "玉米大斑病", null, null, List.<KnowledgeHitVO>of(), "");

        assertEquals("BLOCKED", decision.action());
    }

    @Test
    void missingRuleAndNoHitsThenBlock() {
        DataStore dataStore = mock(DataStore.class);
        DocumentRuleService documentRuleService = mock(DocumentRuleService.class);
        when(dataStore.findRule(anyString(), anyString())).thenReturn(null);
        when(documentRuleService.build(anyString(), anyString(), any(), anyString())).thenReturn(null);

        RuleEngineService engine = new RuleEngineService(dataStore, documentRuleService);
        RuleEngineService.Decision decision = engine.evaluate(
                "玉米", "未知病害", BigDecimal.valueOf(20), BigDecimal.valueOf(30));

        assertEquals("BLOCKED", decision.action());
    }

    private PestRule rule() {
        PestRule rule = new PestRule();
        rule.setCrop("玉米");
        rule.setDisease("玉米大斑病");
        rule.setMinLeafRate(BigDecimal.valueOf(5));
        rule.setMinDiseaseIndex(BigDecimal.valueOf(12));
        return rule;
    }
}
