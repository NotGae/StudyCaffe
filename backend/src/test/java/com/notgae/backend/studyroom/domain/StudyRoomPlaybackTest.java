package com.notgae.backend.studyroom.domain;

import com.notgae.backend.member.domain.Member;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomPlaybackTest {

    private static final String VIDEO_ID =
            "dQw4w9WgXcQ";

    private static final Instant T0 =
            Instant.parse("2026-10-30T00:00:00Z");

    private StudyRoom room;

    @BeforeEach
    void setUp() {

        Member owner = mock(Member.class);

        room = StudyRoom.builder()
                .owner(owner)
                .name("실시간 같이보기 테스트")
                .description("플레이어 상태 테스트")
                .capacity(5)
                .build();
    }

    @Test
    void newRoom_startsStopped() {

        var snapshot = room.playbackSnapshot(T0);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(snapshot.videoId()).isNull();
        assertThat(snapshot.anchorAt()).isNull();
        assertThat(snapshot.currentPositionMs()).isZero();
        assertThat(snapshot.revision()).isZero();
    }

    @Test
    void watchDisabled_cannotStartPlayback() {

        assertThatThrownBy(
                () -> room.startPlayback(
                        VIDEO_ID,
                        0L,
                        T0
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void playingPosition_increasesWithServerTime() {

        room.changeWatchEnabled(true);

        room.startPlayback(VIDEO_ID, 30_000L, T0);

        var snapshot = room.playbackSnapshot(
                T0.plusSeconds(10)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(40_000L);

        assertThat(snapshot.basePositionMs())
                .isEqualTo(30_000L);

        assertThat(snapshot.anchorAt()).isEqualTo(T0);
        assertThat(snapshot.revision()).isEqualTo(1L);
    }

    @Test
    void pausedPosition_doesNotIncrease() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 30_000L, T0);

        room.pausePlayback(T0.plusSeconds(10));

        var snapshot = room.playbackSnapshot(
                T0.plusSeconds(100)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(40_000L);

        assertThat(snapshot.anchorAt()).isNull();
        assertThat(snapshot.revision()).isEqualTo(2L);
    }

    @Test
    void resume_continuesFromPausedPosition() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 30_000L, T0);

        room.pausePlayback(T0.plusSeconds(10));

        // 20초 동안 일시정지되어 있어도
        // 재생 위치는 증가하면 안 된다.
        room.resumePlayback(T0.plusSeconds(30));

        var snapshot = room.playbackSnapshot(
                T0.plusSeconds(35)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(45_000L);

        assertThat(snapshot.revision()).isEqualTo(3L);
    }

    @Test
    void seekWhilePlaying_resetsTimeAnchor() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 0L, T0);

        room.seekPlayback(
                60_000L,
                T0.plusSeconds(10)
        );

        var snapshot = room.playbackSnapshot(
                T0.plusSeconds(15)
        );

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(65_000L);

        assertThat(snapshot.anchorAt())
                .isEqualTo(T0.plusSeconds(10));
    }

    @Test
    void seekWhilePaused_remainsPaused() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 0L, T0);

        room.pausePlayback(T0.plusSeconds(5));

        room.seekPlayback(
                120_000L,
                T0.plusSeconds(10)
        );

        var snapshot = room.playbackSnapshot(
                T0.plusSeconds(100)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(120_000L);

        assertThat(snapshot.anchorAt()).isNull();
    }

    @Test
    void stop_clearsAllPlaybackData() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 30_000L, T0);

        room.stopPlayback();

        var snapshot = room.playbackSnapshot(
                T0.plusSeconds(10)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(snapshot.videoId()).isNull();
        assertThat(snapshot.anchorAt()).isNull();
        assertThat(snapshot.currentPositionMs()).isZero();
        assertThat(snapshot.revision()).isEqualTo(2L);

        // 반복 정지는 버전 증가 없음
        room.stopPlayback();

        assertThat(room.playbackSnapshot(T0).revision())
                .isEqualTo(2L);
    }

    @Test
    void turningWatchOff_pausesAndPreservesPlayback() {
        room.changeWatchEnabled(true);
        room.enableAutoPlayback();
        room.startPlayback(VIDEO_ID, 15_000L, T0);
        room.changeWatchEnabled(false, T0.plusSeconds(10));

        var paused = room.playbackSnapshot(T0.plusSeconds(30));
        assertThat(room.isWatchEnabled()).isFalse();
        assertThat(room.isAutoPlaybackEnabled()).isFalse();
        assertThat(paused.status()).isEqualTo(StudyRoomPlaybackStatus.PAUSED);
        assertThat(paused.videoId()).isEqualTo(VIDEO_ID);
        assertThat(paused.anchorAt()).isNull();
        assertThat(paused.currentPositionMs()).isEqualTo(25_000L);
        assertThat(paused.revision()).isEqualTo(2L);

        room.changeWatchEnabled(true, T0.plusSeconds(35));
        var later = room.playbackSnapshot(T0.plusSeconds(40));
        assertThat(later.status()).isEqualTo(StudyRoomPlaybackStatus.PAUSED);
        assertThat(later.currentPositionMs()).isEqualTo(paused.currentPositionMs());
        assertThat(later.revision()).isEqualTo(paused.revision());
        assertThat(room.isAutoPlaybackEnabled()).isFalse();
    }

    @Test
    void closedRoom_stopsAndRejectsPlayback() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 0L, T0);

        room.close();

        assertThat(room.playbackSnapshot(T0).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThatThrownBy(
                () -> room.startPlayback(
                        VIDEO_ID,
                        0L,
                        T0.plusSeconds(1)
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void invalidInputs_areRejectedWithoutChangingState() {

        room.changeWatchEnabled(true);

        assertThatThrownBy(
                () -> room.startPlayback(
                        "invalid",
                        0L,
                        T0
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(
                () -> room.startPlayback(
                        VIDEO_ID,
                        -1L,
                        T0
                )
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(room.playbackSnapshot(T0).revision())
                .isZero();
    }

    @Test
    void invalidTransitions_areRejected() {

        room.changeWatchEnabled(true);

        assertThatThrownBy(
                () -> room.pausePlayback(T0)
        ).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(
                () -> room.resumePlayback(T0)
        ).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(
                () -> room.seekPlayback(10_000L, T0)
        ).isInstanceOf(IllegalStateException.class);

        assertThat(room.playbackSnapshot(T0).revision())
                .isZero();
    }

    @Test
    void serverClockBeforeAnchor_doesNotMoveBackwards() {

        room.changeWatchEnabled(true);
        room.startPlayback(VIDEO_ID, 30_000L, T0);

        var snapshot = room.playbackSnapshot(
                T0.minusSeconds(2)
        );

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(30_000L);
    }
}