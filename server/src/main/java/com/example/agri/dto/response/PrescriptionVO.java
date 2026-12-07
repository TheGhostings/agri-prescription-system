package com.example.agri.dto.response;

import java.util.List;

public record PrescriptionVO(
        Long id,
        String diseaseName,
        String startCondition,
        String agentName,
        String formulation,
        String concentration,
        String dosagePerMu,
        String applicationWindow,
        String precautions,
        List<String> ragRefs,
        RuleHitVO ruleHit,
        String status,
        String reviewerNote,
        String createTime
) {
}
