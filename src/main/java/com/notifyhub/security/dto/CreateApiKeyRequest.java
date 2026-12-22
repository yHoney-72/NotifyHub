package com.notifyhub.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateApiKeyRequest(
        @NotBlank(message = "API key name is required")
        @Size(max = 100, message = "API key name cannot exceed 100 characters")
        String name
) {
}
