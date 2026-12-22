package com.notifyhub.security.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RefreshRateLimiter {

    private static final String KEY_PREFIX = "notifyhub:rate-limit:refresh:";
    private static final int MAX_REQUESTS = 5;
    private static final String WINDOW_SECONDS = "60";

    private static final DefaultRedisScript<Long> INCREMENT_WITH_TTL_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local current = redis.call('INCR', KEYS[1])
                    if current == 1 then
                        redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1]))
                    end
                    return current
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    public boolean allow(String key) {
        String redisKey = KEY_PREFIX + key;
        Long requestCount = redisTemplate.execute(
                INCREMENT_WITH_TTL_SCRIPT,
                List.of(redisKey),
                WINDOW_SECONDS
        );

        if (requestCount == null) {
            throw new IllegalStateException("Redis did not return a rate-limit counter");
        }

        return requestCount <= MAX_REQUESTS;
    }
}