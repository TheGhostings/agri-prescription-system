package com.example.agri.dto.response;

import java.util.List;

public record ConsultResponse(
        String traceId,
        String status,
        String reason,
        PrescriptionVO prescription,
        List<KnowledgeHitVO> references,
        boolean degraded,
        String degradeReason,
        String aiExplanation,
        String hint,
        HandoffVO handoff
) {
}
