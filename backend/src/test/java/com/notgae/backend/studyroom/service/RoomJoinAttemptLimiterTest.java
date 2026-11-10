package com.notgae.backend.studyroom.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomJoinAttemptLimiterTest {

    @Mock
    StringRedisTemplate redisTemplate;

    @InjectMocks
    RoomJoinAttemptLimiter limiter;

    private final UUID memberId = UUID.randomUUID();

    @Test
    void fifthAttemptAllowed() {

        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                eq("600")
        )).thenReturn(5L);

        assertThatCode(() ->
                limiter.acquire(memberId, 3L)
        ).doesNotThrowAnyException();
    }

    @Test
    void sixthAttemptRejected() {

        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                eq("600")
        )).thenReturn(6L);

        assertThatThrownBy(() ->
                limiter.acquire(memberId, 3L)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(429)
        );
    }

    @Test
    void redisUnavailableDoesNotAllowRequest() {

        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                eq("600")
        )).thenReturn(null);

        assertThatThrownBy(() ->
                limiter.acquire(memberId, 3L)
        ).isInstanceOf(IllegalStateException.class);
    }
}