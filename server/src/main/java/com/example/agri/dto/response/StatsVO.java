package com.example.agri.dto.response;

public record StatsVO(
        long consultationCount,
        long prescriptionCount,
        long blockedCount,
        long pendingCount,
        long appointmentCount,
        long documentCount,
        long handoffCount
) {
}
