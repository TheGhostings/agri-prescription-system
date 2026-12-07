package com.example.agri.dto.response;

public record WeatherVO(
        String crop,
        String disease,
        String window,
        String advice,
        boolean degraded,
        String degradeReason
) {
}
