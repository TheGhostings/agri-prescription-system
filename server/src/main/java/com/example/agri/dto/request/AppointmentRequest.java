package com.example.agri.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AppointmentRequest(
        @NotBlank(message = "专家姓名不能为空") String expertName,
        @NotBlank(message = "预约时间不能为空") String appointmentTime,
        @NotBlank(message = "咨询主题不能为空") String topic
) {
}
