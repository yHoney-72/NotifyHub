package com.notifyhub.security.dto;

import java.time.LocalDateTime;

public record ApiKeyResponse(
        Long id,
        String name,
        String keyPrefix,
        boolean revoked,
        LocalDateTime createdAt,
        LocalDateTime revokedAt,
        LocalDateTime lastUsedAt
) {
}
