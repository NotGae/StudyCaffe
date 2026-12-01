
package com.notgae.backend.studyroom.domain;

import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStopReason;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.watch.domain.StudyRoomQueueStatus;

import com.notgae.backend.member.domain.Member;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomWatchPlaybackConsistencyTest {

    private static final Long ROOM_ID = 3L;
    private static final String VIDEO_ID = "abcdefghijk";

    private static final Instant NOW =
            Instant.parse("2026-11-05T09:00:00Z");

    private Member owner;
    private StudyRoom room;

    @BeforeEach
    void setUp() {

        owner = mock(Member.class);

        room = StudyRoom.builder()
                .owner(owner)
                .name("같이보기 정합성 테스트")
                .description("8-6-6-4")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(
                room,
                "id",
                ROOM_ID
        );

        room.changeWatchEnabled(true);
    }

    @Test
    void watchOff_pausesPlaybackAndDisablesAuto() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                10_000L,
                NOW.minusSeconds(5)
        );

        long oldPlaybackRevision = room.playbackRevision();
        long oldAutoRevision = room.getAutoPlaybackRevision();

        room.changeWatchEnabled(false, NOW);

        var snapshot = room.playbackSnapshot(NOW);

        assertThat(room.isWatchEnabled()).isFalse();
        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.videoId()).isEqualTo(VIDEO_ID);
        assertThat(snapshot.currentPositionMs())
                .isEqualTo(15_000L);

        assertThat(snapshot.anchorAt()).isNull();

        assertThat(room.getPlaybackStopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.MANUAL);

        assertThat(room.playbackRevision())
                .isEqualTo(oldPlaybackRevision + 1);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(oldAutoRevision + 1);
    }

    @Test
    void watchOff_preservesPlayingQueueItem() {

        StudyRoomPlaylistItem item =
                StudyRoomPlaylistItem.of(
                        room,
                        owner,
                        VIDEO_ID,
                        0L
                );

        ReflectionTestUtils.setField(
                item,
                "id",
                12L
        );

        item.setValidatedMetadata(
                120_000L,
                "테스트 영상",
                "테스트 채널"
        );

        Instant startedAt = NOW.minusSeconds(5);

        item.markPlaying(startedAt);

        room.changePlaybackItem(item);
        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                0L,
                startedAt
        );

        room.changeWatchEnabled(false, NOW);

        assertThat(room.getPlaybackItem()).isSameAs(item);
        assertThat(room.getPlaybackItem().getId())
                .isEqualTo(12L);

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);
    }

    @Test
    void watchOn_doesNotAutomaticallyResume() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                5_000L,
                NOW.minusSeconds(5)
        );

        room.changeWatchEnabled(false, NOW);

        long revision = room.playbackRevision();
        long autoRevision = room.getAutoPlaybackRevision();

        room.changeWatchEnabled(
                true,
                NOW.plusSeconds(30)
        );

        var snapshot =
                room.playbackSnapshot(NOW.plusSeconds(30));

        assertThat(room.isWatchEnabled()).isTrue();
        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(10_000L);

        assertThat(room.playbackRevision())
                .isEqualTo(revision);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(autoRevision);
    }

    @Test
    void repeatedWatchOff_isIdempotent() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                0L,
                NOW.minusSeconds(5)
        );

        room.changeWatchEnabled(false, NOW);

        long playbackRevision = room.playbackRevision();
        long autoRevision = room.getAutoPlaybackRevision();

        room.changeWatchEnabled(
                false,
                NOW.plusSeconds(30)
        );

        assertThat(room.playbackRevision())
                .isEqualTo(playbackRevision);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(autoRevision);

        assertThat(room.playbackSnapshot(
                NOW.plusSeconds(30)
        ).currentPositionMs()).isEqualTo(5_000L);
    }

    @Test
    void idleWatchOff_disablesAutoWithoutPlaybackChange() {

        room.enableAutoPlayback();

        long playbackRevision = room.playbackRevision();
        long autoRevision = room.getAutoPlaybackRevision();

        room.changeWatchEnabled(false, NOW);

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.playbackRevision())
                .isEqualTo(playbackRevision);

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(autoRevision + 1);
    }

    @Test
    void legacyMethod_cannotStopActiveVideoWithoutTime() {

        room.startPlayback(
                VIDEO_ID,
                0L,
                NOW.minusSeconds(5)
        );

        assertThatThrownBy(
                () -> room.changeWatchEnabled(false)
        ).isInstanceOf(IllegalStateException.class);

        // 거부된 요청은 상태를 변경하지 않는다.
        assertThat(room.isWatchEnabled()).isTrue();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);
    }
}
