package com.example.agri.dto.response;

public record HandoffMessageVO(
        Long id,
        Long handoffId,
        String type,
        String senderRole,
        String senderName,
        String content,
        String createTime,
        Long prescriptionId
) {
}
