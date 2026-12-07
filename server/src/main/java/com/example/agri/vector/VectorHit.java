package com.example.agri.vector;

import java.util.Map;

public record VectorHit(
        String id,
        String text,
        double score,
        Map<String, Object> metadata
) {
}
