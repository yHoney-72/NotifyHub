package com.notifyhub.security.service;

import com.notifyhub.exception.ResourceNotFoundException;
import com.notifyhub.security.dto.ApiKeyCreatedResponse;
import com.notifyhub.security.dto.ApiKeyResponse;
import com.notifyhub.security.entity.ApiKey;
import com.notifyhub.security.entity.AppUser;
import com.notifyhub.security.repository.ApiKeyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final String KEY_PREFIX_TAG = "nh_";

    private final ApiKeyRepository apiKeyRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public ApiKeyCreatedResponse createApiKey(AppUser user, String name) {
        String rawKey = generateRawKey();
        String keyPrefix = rawKey.substring(0, Math.min(rawKey.length(), 11));
        String keyHash = hashKey(rawKey);

        ApiKey apiKey = new ApiKey(user, name.trim(), keyPrefix, keyHash);
        ApiKey saved = apiKeyRepository.save(apiKey);

        return new ApiKeyCreatedResponse(
                saved.getId(),
                saved.getName(),
                saved.getKeyPrefix(),
                rawKey,
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> listApiKeys(AppUser user) {
        return apiKeyRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void revokeApiKey(AppUser user, Long id) {
        ApiKey apiKey = apiKeyRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + id));

        if (!apiKey.isRevoked()) {
            apiKey.setRevoked(true);
            apiKey.setRevokedAt(LocalDateTime.now());
            apiKeyRepository.save(apiKey);
        }
    }

    @Transactional
    public Optional<AppUser> authenticate(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.empty();
        }

        String keyHash = hashKey(rawKey.trim());
        Optional<ApiKey> found = apiKeyRepository.findByKeyHashAndRevokedFalse(keyHash);
        found.ifPresent(apiKey -> {
            apiKey.setLastUsedAt(LocalDateTime.now());
            apiKeyRepository.save(apiKey);
        });

        return found.map(ApiKey::getUser);
    }

    private ApiKeyResponse toResponse(ApiKey apiKey) {
        return new ApiKeyResponse(
                apiKey.getId(),
                apiKey.getName(),
                apiKey.getKeyPrefix(),
                apiKey.isRevoked(),
                apiKey.getCreatedAt(),
                apiKey.getRevokedAt(),
                apiKey.getLastUsedAt()
        );
    }

    private String generateRawKey() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return KEY_PREFIX_TAG + Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    String hashKey(String rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
