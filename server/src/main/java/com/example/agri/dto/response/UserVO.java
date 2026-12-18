package com.example.agri.dto.response;

public record UserVO(
        Long id,
        String username,
        String realName,
        String roleCode,
        Integer status
) {
}
