package com.notgae.backend.studyroom.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRoomPlayback {

    private static final Pattern VIDEO_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{11}$");

    @Enumerated(EnumType.STRING)
    @Column(
            name = "playback_status",
            nullable = false,
            length = 16
    )
    private StudyRoomPlaybackStatus status =
            StudyRoomPlaybackStatus.STOPPED;

    @Column(
            name = "playback_video_id",
            length = 11
    )
    private String videoId;

    @Column(
            name = "playback_position_ms",
            nullable = false
    )
    private long positionMs = 0L;

    @Column(name = "playback_anchor_at")
    private Instant anchorAt;

    @Column(
            name = "playback_revision",
            nullable = false
    )
    private long revision = 0L;

    public static StudyRoomPlayback stopped() {
        return new StudyRoomPlayback();
    }

    // =========================================
    // 1. 재생 시작 / 영상 변경
    // =========================================

    void play(
            String videoId,
            long startPositionMs,
            Instant now
    ) {
        validateVideoId(videoId);
        validatePosition(startPositionMs);
        Objects.requireNonNull(now, "기준 시각은 필수입니다.");

        incrementRevision();

        this.status = StudyRoomPlaybackStatus.PLAYING;
        this.videoId = videoId;
        this.positionMs = startPositionMs;
        this.anchorAt = now;
    }

    // =========================================
    // 2. 일시정지
    // =========================================

    void pause(Instant now) {

        Objects.requireNonNull(now, "기준 시각은 필수입니다.");

        if (status != StudyRoomPlaybackStatus.PLAYING) {
            throw new IllegalStateException(
                    "재생 중인 영상만 일시정지할 수 있습니다."
            );
        }

        long currentPosition = positionAt(now);

        incrementRevision();

        this.positionMs = currentPosition;
        this.anchorAt = null;
        this.status = StudyRoomPlaybackStatus.PAUSED;
    }

    // =========================================
    // 3. 재개
    // =========================================

    void resume(Instant now) {

        Objects.requireNonNull(now, "기준 시각은 필수입니다.");

        if (status != StudyRoomPlaybackStatus.PAUSED) {
            throw new IllegalStateException(
                    "일시정지된 영상만 재개할 수 있습니다."
            );
        }

        incrementRevision();

        this.status = StudyRoomPlaybackStatus.PLAYING;
        this.anchorAt = now;
    }

    // =========================================
    // 4. 재생 위치 이동
    // =========================================

    void seek(
            long newPositionMs,
            Instant now
    ) {
        validatePosition(newPositionMs);
        Objects.requireNonNull(now, "기준 시각은 필수입니다.");

        if (status == StudyRoomPlaybackStatus.STOPPED) {
            throw new IllegalStateException(
                    "정지 상태에서는 탐색할 수 없습니다."
            );
        }

        incrementRevision();

        this.positionMs = newPositionMs;

        // 재생 중이면 탐색 지점에서 시간 재계산 시작
        // 일시정지 상태라면 위치만 변경
        this.anchorAt =
                status == StudyRoomPlaybackStatus.PLAYING
                        ? now
                        : null;
    }

    // =========================================
    // 5. 정지
    // =========================================

    void stop() {

        // 반복 정지는 상태 변경이 없으므로 revision 유지
        if (status == StudyRoomPlaybackStatus.STOPPED) {
            return;
        }

        incrementRevision();

        this.status = StudyRoomPlaybackStatus.STOPPED;
        this.videoId = null;
        this.positionMs = 0L;
        this.anchorAt = null;
    }

    // =========================================
    // 6. 서버 기준 현재 위치 계산
    // =========================================

    public long positionAt(Instant now) {

        Objects.requireNonNull(now, "조회 시각은 필수입니다.");

        if (status == StudyRoomPlaybackStatus.STOPPED) {
            return 0L;
        }

        if (status == StudyRoomPlaybackStatus.PAUSED) {
            return positionMs;
        }

        long elapsedMs;

        try {
            elapsedMs = Math.max(
                    0L,
                    Duration.between(anchorAt, now).toMillis()
            );
        } catch (ArithmeticException ex) {
            elapsedMs = now.isBefore(anchorAt)
                    ? 0L
                    : Long.MAX_VALUE;
        }

        // long 덧셈 오버플로 방지
        if (elapsedMs >= Long.MAX_VALUE - positionMs) {
            return Long.MAX_VALUE;
        }

        return positionMs + elapsedMs;
    }

    // =========================================
    // 7. 스냅샷
    // =========================================

    StudyRoomPlaybackSnapshot snapshot(
            Long roomId,
            Instant now
    ) {
        return new StudyRoomPlaybackSnapshot(
                roomId,
                status,
                videoId,
                positionMs,
                anchorAt,
                positionAt(now),
                revision,
                now
        );
    }

    // =========================================
    // 내부 검증
    // =========================================

    private void incrementRevision() {

        if (revision == Long.MAX_VALUE) {
            throw new IllegalStateException(
                    "재생 상태 버전 한도를 초과했습니다."
            );
        }

        revision++;
    }

    private static void validateVideoId(String videoId) {

        if (videoId == null
                || !VIDEO_ID_PATTERN.matcher(videoId).matches()) {
            throw new IllegalArgumentException(
                    "올바르지 않은 YouTube videoId입니다."
            );
        }
    }

    private static void validatePosition(long positionMs) {

        if (positionMs < 0) {
            throw new IllegalArgumentException(
                    "재생 위치는 0 이상이어야 합니다."
            );
        }
    }
}
