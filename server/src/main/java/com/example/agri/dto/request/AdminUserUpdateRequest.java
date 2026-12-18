package com.example.agri.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AdminUserUpdateRequest(
        @NotBlank(message = "角色不能为空") String roleCode,
        @NotNull(message = "状态不能为空") Integer status
) {
}
