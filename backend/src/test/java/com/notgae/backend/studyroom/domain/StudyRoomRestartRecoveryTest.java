package com.notgae.backend.studyroom.domain;

import com.notgae.backend.member.domain.Member;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomRestartRecoveryTest {

    private static final String VIDEO_ID = "abcdefghijk";

    private static final Instant STARTED_AT =
            Instant.parse("2026-11-05T01:00:00Z");

    private static final Instant RESTARTED_AT =
            Instant.parse("2026-11-05T03:00:00Z");

    private StudyRoom room;

    @BeforeEach
    void setUp() {

        room = StudyRoom.builder()
                .owner(mock(Member.class))
                .name("서버 재시작 복구 테스트")
                .description("8-6-6-3")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(room, "id", 3L);

        room.changeWatchEnabled(true);
    }

    @Test
    void playing_recoveryFreezesAtPersistedPosition() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                15_000L,
                STARTED_AT
        );

        long oldPlaybackRevision = room.playbackRevision();
        long oldAutoRevision = room.getAutoPlaybackRevision();

        boolean changed =
                room.recoverAfterServerRestart(RESTARTED_AT);

        assertThat(changed).isTrue();

        var snapshot = room.playbackSnapshot(RESTARTED_AT);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.videoId())
                .isEqualTo(VIDEO_ID);

        // 서버가 꺼진 2시간은 재생 시간에 포함하지 않음
        assertThat(snapshot.currentPositionMs())
                .isEqualTo(15_000L);

        assertThat(snapshot.anchorAt()).isNull();

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.getPlaybackStopReason())
                .isEqualTo(
                        StudyRoomPlaybackStopReason.OWNER_OFFLINE
                );

        assertThat(room.playbackRevision())
                .isEqualTo(oldPlaybackRevision + 1);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(oldAutoRevision + 1);
    }

    @Test
    void manualPlaying_alsoPausesAfterRestart() {

        // 자동재생은 OFF지만 영상은 수동으로 재생 중
        room.startPlayback(
                VIDEO_ID,
                30_000L,
                STARTED_AT
        );

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        boolean changed =
                room.recoverAfterServerRestart(RESTARTED_AT);

        assertThat(changed).isTrue();

        var snapshot = room.playbackSnapshot(RESTARTED_AT);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(30_000L);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.getPlaybackStopReason())
                .isEqualTo(
                        StudyRoomPlaybackStopReason.OWNER_OFFLINE
                );
    }

    @Test
    void pausedWithAutoEnabled_disablesAutoOnly() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                10_000L,
                STARTED_AT
        );

        room.pausePlayback(
                STARTED_AT.plusSeconds(5)
        );

        long position = room.playbackSnapshot(RESTARTED_AT)
                .currentPositionMs();

        long oldPlaybackRevision = room.playbackRevision();
        long oldAutoRevision = room.getAutoPlaybackRevision();

        boolean changed =
                room.recoverAfterServerRestart(RESTARTED_AT);

        assertThat(changed).isTrue();

        assertThat(room.playbackSnapshot(RESTARTED_AT)
                .currentPositionMs())
                .isEqualTo(position);

        assertThat(room.playbackRevision())
                .isEqualTo(oldPlaybackRevision);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(oldAutoRevision + 1);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();
    }

    @Test
    void stoppedWithAutoEnabled_disablesAutoWithoutPlaybackChange() {

        room.enableAutoPlayback();

        long oldPlaybackRevision = room.playbackRevision();
        long oldAutoRevision = room.getAutoPlaybackRevision();

        boolean changed =
                room.recoverAfterServerRestart(RESTARTED_AT);

        assertThat(changed).isTrue();

        assertThat(room.playbackSnapshot(RESTARTED_AT).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(room.playbackRevision())
                .isEqualTo(oldPlaybackRevision);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(oldAutoRevision + 1);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();
    }

    @Test
    void repeatedRecovery_isIdempotent() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                10_000L,
                STARTED_AT
        );

        assertThat(
                room.recoverAfterServerRestart(RESTARTED_AT)
        ).isTrue();

        long playbackRevision = room.playbackRevision();
        long autoRevision = room.getAutoPlaybackRevision();

        assertThat(
                room.recoverAfterServerRestart(
                        RESTARTED_AT.plusSeconds(10)
                )
        ).isFalse();

        assertThat(room.playbackRevision())
                .isEqualTo(playbackRevision);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(autoRevision);

        assertThat(room.playbackSnapshot(
                RESTARTED_AT.plusSeconds(10)
        ).currentPositionMs()).isEqualTo(10_000L);
    }

    @Test
    void alreadyStoppedAndAutoDisabled_isNoOp() {

        boolean changed =
                room.recoverAfterServerRestart(RESTARTED_AT);

        assertThat(changed).isFalse();

        assertThat(room.playbackRevision()).isZero();

        assertThat(room.getAutoPlaybackRevision()).isZero();
    }
}