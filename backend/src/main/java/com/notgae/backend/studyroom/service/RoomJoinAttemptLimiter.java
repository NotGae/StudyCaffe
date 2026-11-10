package com.notgae.backend.studyroom.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RoomJoinAttemptLimiter {

    private static final long MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 600;

    private static final RedisScript<Long> ATTEMPT_SCRIPT =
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

    public void acquire(UUID memberId, Long roomId) {

        String key = "studyroom:join:attempt:"
                + roomId + ":" + memberId;

        Long attempts = redisTemplate.execute(
                ATTEMPT_SCRIPT,
                List.of(key),
                String.valueOf(WINDOW_SECONDS)
        );

        if (attempts == null) {
            throw new IllegalStateException(
                    "비밀번호 시도 횟수를 확인할 수 없습니다."
            );
        }

        if (attempts > MAX_ATTEMPTS) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "비밀번호 시도 횟수를 초과했습니다. 잠시 후 다시 시도해주세요."
            );
        }
    }
}
