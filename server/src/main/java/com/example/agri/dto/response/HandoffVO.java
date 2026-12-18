package com.example.agri.dto.response;

public record HandoffVO(
        Long handoffId,
        String traceId,
        String status,
        String reason,
        String calendarTrace
) {
}
