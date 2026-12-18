package com.example.agri.dto.request;

import jakarta.validation.constraints.NotBlank;

public record HandoffPrescriptionRequest(
        @NotBlank(message = "病害名称不能为空") String diseaseName,
        @NotBlank(message = "药剂名称不能为空") String agentName,
        String formulation,
        String concentration,
        String dosagePerMu,
        String applicationWindow,
        String precautions,
        String startCondition
) {
}
