package com.example.agri.dto.response;

public record KnowledgeHitVO(
        String docNo,
        String title,
        String quote,
        double score,
        boolean degraded,
        String sourceText,
        String keyThreshold
) {
    public KnowledgeHitVO(String docNo, String title, String quote, double score, boolean degraded) {
        this(docNo, title, quote, score, degraded, "", "");
    }
}
