package com.notgae.backend.studyroom.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StudyRoomVideoMetadataAttemptLimiter {

    // 초기 정책: 회원별 60초 동안 최대 10회
    private static final long MAX_ATTEMPTS = 10;
    private static final long WINDOW_SECONDS = 60;

    private static final RedisScript<Long> SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local count = redis.call('INCR', KEYS[1])

                    if count == 1 then
                        redis.call('EXPIRE', KEYS[1], ARGV[1])
                    end

                    return count
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    public void acquire(UUID memberId) {
        Objects.requireNonNull(memberId);

        String key = "studyroom:youtube-metadata:attempt:"
                + memberId;

        Long attempts;

        try {
            attempts = redisTemplate.execute(
                    SCRIPT,
                    List.of(key),
                    String.valueOf(WINDOW_SECONDS)
            );
        } catch (DataAccessException ex) {
            // Redis 장애 시 제한을 우회하지 않는다.
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "영상 신청 제한 상태를 확인할 수 없습니다.",
                    ex
            );
        }

        if (attempts == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "영상 신청 제한 상태를 확인할 수 없습니다."
            );
        }

        if (attempts > MAX_ATTEMPTS) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "영상 검증 요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."
            );
        }
    }
}
