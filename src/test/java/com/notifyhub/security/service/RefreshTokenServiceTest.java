package com.notifyhub.security.service;

import com.notifyhub.security.entity.AppUser;
import com.notifyhub.security.entity.RefreshToken;
import com.notifyhub.security.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @Test
    void rotateRefreshTokenShouldPreserveTokenFamily() {
        AppUser user = new AppUser("honey", "hashed", "USER");
        RefreshToken oldToken = new RefreshToken(
                user,
                "old-hash",
                "family-123",
                LocalDateTime.now().plusDays(1),
                "JUnit",
                "127.0.0.1"
        );

        refreshTokenService.rotateRefreshToken(oldToken, "JUnit", "127.0.0.1");

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());

        RefreshToken savedToken = captor.getValue();
        assertEquals("family-123", savedToken.getTokenFamily());
        assertNotEquals("old-hash", savedToken.getTokenHash());
    }
}
