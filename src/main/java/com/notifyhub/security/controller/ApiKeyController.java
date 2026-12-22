package com.notifyhub.security.controller;

import com.notifyhub.exception.BadRequestException;
import com.notifyhub.exception.ResourceNotFoundException;
import com.notifyhub.security.dto.ApiKeyCreatedResponse;
import com.notifyhub.security.dto.ApiKeyResponse;
import com.notifyhub.security.dto.CreateApiKeyRequest;
import com.notifyhub.security.entity.AppUser;
import com.notifyhub.security.repository.UserRepository;
import com.notifyhub.security.service.ApiKeyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/api-keys")
@PreAuthorize("hasRole('USER')")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;
    private final UserRepository userRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiKeyCreatedResponse createApiKey(@Valid @RequestBody CreateApiKeyRequest request) {
        return apiKeyService.createApiKey(getCurrentUser(), request.name());
    }

    @GetMapping
    public List<ApiKeyResponse> listApiKeys() {
        return apiKeyService.listApiKeys(getCurrentUser());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeApiKey(@PathVariable Long id) {
        apiKeyService.revokeApiKey(getCurrentUser(), id);
    }

    private AppUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new BadRequestException("Authenticated user is required");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + authentication.getName()));
    }
}
