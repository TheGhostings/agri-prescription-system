package com.example.agri.dto.response;

public record AppointmentVO(
        Long id,
        String expertName,
        String appointmentTime,
        String topic,
        String calendarTrace,
        String status,
        Boolean degraded,
        String degradeReason
) {
}
