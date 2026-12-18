package com.example.agri.dto.request;

import jakarta.validation.constraints.NotBlank;

public record HandoffReplyRequest(
        @NotBlank(message = "回复内容不能为空") String content
) {
}
