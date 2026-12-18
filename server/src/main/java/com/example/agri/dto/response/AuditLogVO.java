package com.example.agri.dto.response;

public record AuditLogVO(
        Long id,
        String traceId,
        Long operatorId,
        String operation,
        String detail,
        String createTime
) {
}
