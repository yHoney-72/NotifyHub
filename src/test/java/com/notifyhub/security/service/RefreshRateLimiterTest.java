package com.notifyhub.security.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RefreshRateLimiterTest {

    private StringRedisTemplate redisTemplate;
    private RefreshRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        rateLimiter = new RefreshRateLimiter(redisTemplate);
    }

    @Test
    void shouldAllowFirstRequestUsingAtomicScript() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("notifyhub:rate-limit:refresh:127.0.0.1")),
                eq("60")
        )).thenReturn(1L);

        assertTrue(rateLimiter.allow("127.0.0.1"));

        verify(redisTemplate).execute(
                any(RedisScript.class),
                eq(List.of("notifyhub:rate-limit:refresh:127.0.0.1")),
                eq("60")
        );
    }

    @Test
    void shouldAllowRequestsOneThroughFive() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("notifyhub:rate-limit:refresh:client")),
                eq("60")
        )).thenReturn(1L, 2L, 3L, 4L, 5L);

        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimiter.allow("client"));
        }
    }

    @Test
    void shouldRejectSixthRequest() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                eq(List.of("notifyhub:rate-limit:refresh:client")),
                eq("60")
        )).thenReturn(1L, 2L, 3L, 4L, 5L, 6L);

        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimiter.allow("client"));
        }

        assertFalse(rateLimiter.allow("client"));
    }
}
