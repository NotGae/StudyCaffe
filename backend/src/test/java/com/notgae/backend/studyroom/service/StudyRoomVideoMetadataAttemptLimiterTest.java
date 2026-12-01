package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.service.StudyRoomVideoMetadataAttemptLimiter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomVideoMetadataAttemptLimiterTest {

    @Mock
    StringRedisTemplate redisTemplate;

    @InjectMocks
    StudyRoomVideoMetadataAttemptLimiter limiter;

    private final UUID memberId = UUID.randomUUID();

    @Test
    void tenthAttemptAllowedButEleventhRejected() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                eq("60")
        )).thenReturn(10L, 11L);

        assertThatCode(() -> limiter.acquire(memberId))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.acquire(memberId))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value())
                                .isEqualTo(429)
                );
    }

    @Test
    void missingRedisResultFailsClosed() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                eq("60")
        )).thenReturn(null);

        assertThatThrownBy(() -> limiter.acquire(memberId))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value())
                                .isEqualTo(503)
                );
    }
}
