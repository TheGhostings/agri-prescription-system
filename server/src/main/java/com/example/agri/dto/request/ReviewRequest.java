package com.example.agri.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ReviewRequest(
        @NotBlank(message = "复核结论不能为空") String status,
        String reviewerNote
) {
}
