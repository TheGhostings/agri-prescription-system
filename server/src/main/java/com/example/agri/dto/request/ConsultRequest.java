package com.example.agri.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ConsultRequest(
        @NotBlank(message = "作物名称不能为空") String cropName,
        String diseaseGuess,
        @Size(max = 2000, message = "症状描述不超过2000字") String symptomText,
        List<String> imageUrls,
        BigDecimal leafRate,
        BigDecimal diseaseIndex,
        String inputType,
        String leafLevel,
        String severityLevel
) {
}
