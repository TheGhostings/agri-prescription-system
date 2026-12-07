package com.example.agri.dto.response;

import java.util.Set;

public record LoginResponse(
        String token,
        String username,
        String realName,
        String role,
        Set<String> permissions
) {
}
