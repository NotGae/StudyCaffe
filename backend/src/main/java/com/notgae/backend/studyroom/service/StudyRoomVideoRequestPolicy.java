package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.domain.StudyRoomVisibility;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record StudyRoomVideoRequestPolicy(
        int maxMemberItems,
        int maxRoomItems,
        Duration requestInterval
) {

    public static StudyRoomVideoRequestPolicy from(
            StudyRoomVisibility visibility
    ) {
        Objects.requireNonNull(
                visibility,
                "스터디룸 공개 범위가 필요합니다."
        );

        return switch (visibility) {

            case PUBLIC -> new StudyRoomVideoRequestPolicy(
                    3,
                    20,
                    Duration.ofSeconds(30)
            );

            case PRIVATE -> new StudyRoomVideoRequestPolicy(
                    5,
                    30,
                    Duration.ofSeconds(10)
            );
        };
    }

    // ========================================
    // 1. 영상 길이 검증
    // ========================================

    public void validateDuration(long durationMs) {

        if (durationMs <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "영상 길이가 올바르지 않습니다."
            );
        }

    }

    // ========================================
    // 2. 방 전체 및 회원별 개수 검증
    // ========================================

    public void validateCapacity(
            long roomItemCount,
            long memberItemCount
    ) {

        if (roomItemCount < 0 || memberItemCount < 0) {
            throw new IllegalArgumentException(
                    "대기열 개수는 음수일 수 없습니다."
            );
        }

        if (roomItemCount >= maxRoomItems) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "스터디룸의 영상 대기열이 가득 찼습니다."
            );
        }

        if (memberItemCount >= maxMemberItems) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "회원별 최대 영상 신청 개수를 초과했습니다."
            );
        }
    }

    // ========================================
    // 3. 신청 간격 검증
    // ========================================

    public void validateInterval(
            Instant lastAcceptedAt,
            Instant now
    ) {

        Objects.requireNonNull(
                now,
                "현재 시각이 필요합니다."
        );

        // 첫 신청은 간격 제한 없음
        if (lastAcceptedAt == null) {
            return;
        }

        Instant nextAllowedAt =
                lastAcceptedAt.plus(requestInterval);

        if (now.isBefore(nextAllowedAt)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "영상 신청 간격이 지나지 않았습니다."
            );
        }
    }

    // ========================================
    // 4. 전체 검증
    // ========================================

    public void validate(
            long durationMs,
            long roomItemCount,
            long memberItemCount,
            Instant lastAcceptedAt,
            Instant now
    ) {

        validateDuration(durationMs);

        validateCapacity(
                roomItemCount,
                memberItemCount
        );

        validateInterval(
                lastAcceptedAt,
                now
        );
    }
}
