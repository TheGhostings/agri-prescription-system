package com.example.agri.dto.response;

public record HandoffTicketVO(
        Long id,
        Long userId,
        String farmerName,
        String traceId,
        String status,
        String reason,
        String crop,
        String disease,
        String symptom,
        String calendarTrace,
        String createTime,
        int messageCount
) {
}
