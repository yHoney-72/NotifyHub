package com.notifyhub.security.dto;

import java.time.LocalDateTime;

public record ApiKeyCreatedResponse(
        Long id,
        String name,
        String keyPrefix,
        String apiKey,
        LocalDateTime createdAt
) {
}
