package com.example.agri.dto.response;

public record ImageUploadVO(
        String url,
        String filename,
        long size
) {
}
