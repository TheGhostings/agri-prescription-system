package com.example.agri.dto.response;

import java.util.List;

public record SearchResponse(
        List<KnowledgeHitVO> hits,
        boolean degraded,
        String degradeReason
) {
}
