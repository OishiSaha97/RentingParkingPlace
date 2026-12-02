package com.app.dto.response;

import java.time.Instant;

public record LotImageResponse(
        Long id,
        String fileName,
        String originalName,
        String contentType,
        long sizeBytes,
        String url,
        Instant createdAt
) {}
