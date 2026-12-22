package com.notifyhub.security.service;

import com.notifyhub.security.dto.ApiKeyCreatedResponse;
import com.notifyhub.security.entity.ApiKey;
import com.notifyhub.security.entity.AppUser;
import com.notifyhub.security.repository.ApiKeyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @InjectMocks
    private ApiKeyService apiKeyService;

    @Test
    void createApiKeyShouldStoreHashedKeyAndReturnRawKeyOnce() {
        AppUser user = new AppUser("honey", "hashed-pw", "USER");
        when(apiKeyRepository.save(any(ApiKey.class))).thenAnswer(inv -> inv.getArgument(0));

        ApiKeyCreatedResponse response = apiKeyService.createApiKey(user, "orders-service");

        assertNotNull(response.apiKey());
        assertTrue(response.apiKey().startsWith("nh_"));
        assertEquals("orders-service", response.name());

        ArgumentCaptor<ApiKey> captor = ArgumentCaptor.forClass(ApiKey.class);
        verify(apiKeyRepository).save(captor.capture());
        ApiKey saved = captor.getValue();

        assertNotEquals(response.apiKey(), saved.getKeyHash());
        assertEquals(apiKeyService.hashKey(response.apiKey()), saved.getKeyHash());
    }

    @Test
    void authenticateShouldReturnUserForValidKeyAndUpdateLastUsedAt() {
        AppUser user = new AppUser("honey", "hashed-pw", "USER");
        String rawKey = "nh_test-key-value";
        ApiKey stored = new ApiKey(user, "client-app", "nh_test-key", apiKeyService.hashKey(rawKey));

        when(apiKeyRepository.findByKeyHashAndRevokedFalse(apiKeyService.hashKey(rawKey)))
                .thenReturn(Optional.of(stored));

        Optional<AppUser> result = apiKeyService.authenticate(rawKey);

        assertTrue(result.isPresent());
        assertEquals("honey", result.get().getUsername());
        assertNotNull(stored.getLastUsedAt());
        verify(apiKeyRepository).save(stored);
    }

    @Test
    void authenticateShouldReturnEmptyForUnknownOrRevokedKey() {
        when(apiKeyRepository.findByKeyHashAndRevokedFalse(any())).thenReturn(Optional.empty());

        assertTrue(apiKeyService.authenticate("nh_invalid").isEmpty());
        verify(apiKeyRepository, never()).save(any());
    }
}
