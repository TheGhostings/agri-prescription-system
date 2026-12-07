package com.example.agri.dto.response;

public record RuleHitVO(
        Long ruleId,
        String action,
        String riskLevel,
        String startCondition,
        String reason
) {
}
