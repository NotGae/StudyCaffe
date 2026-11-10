package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;

import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;

import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomQueuePlaybackServiceTest {

    private static final Long ROOM_ID = 3L;
    private static final Long ITEM_ID = 10L;

    private static final String VIDEO_ID =
            "dQw4w9WgXcQ";

    private static final Instant NOW =
            Instant.parse("2026-11-03T12:00:00Z");

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    StudyRoomPlaylistItemRepository playlistRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private StudyRoomQueuePlaybackService service;

    private StudyRoom room;
    private StudyRoomPlaylistItem item;

    @BeforeEach
    void setUp() {

        Member owner = mock(Member.class);

        room = StudyRoom.builder()
                .owner(owner)
                .name("FIFO 대기열 테스트")
                .description("자동재생 검증")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(
                room,
                "id",
                ROOM_ID
        );

        room.changeWatchEnabled(true);

        item = StudyRoomPlaylistItem.of(
                room,
                owner,
                VIDEO_ID,
                0L
        );

        ReflectionTestUtils.setField(
                item,
                "id",
                ITEM_ID
        );

        item.setValidatedMetadata(
                120_000L,
                "테스트 영상",
                "테스트 채널"
        );

        service = new StudyRoomQueuePlaybackService(
                roomRepository,
                playlistRepository,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void stubLockedRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    private void stubNextQueuedItem() {
        when(playlistRepository
                .findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                        ROOM_ID,
                        StudyRoomQueueStatus.QUEUED
                ))
                .thenReturn(Optional.of(item));
    }

    // =========================================
    // 1. 정상 FIFO 재생 시작
    // =========================================

    @Test
    void startNext_idleRoom_startsFirstQueuedItem() {

        room.enableAutoPlayback();

        stubLockedRoom();
        stubNextQueuedItem();

        var result = service.startNextIfIdle(
                ROOM_ID,
                0L
        );

        assertThat(result).isPresent();

        var started = result.orElseThrow();

        assertThat(started.itemId()).isEqualTo(ITEM_ID);
        assertThat(started.videoId()).isEqualTo(VIDEO_ID);
        assertThat(started.revision()).isEqualTo(1L);

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(item.getStartedAt())
                .isEqualTo(NOW);

        assertThat(room.getPlaybackItem())
                .isSameAs(item);

        var snapshot = room.playbackSnapshot(NOW);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(snapshot.videoId())
                .isEqualTo(VIDEO_ID);

        assertThat(snapshot.currentPositionMs())
                .isZero();

        assertThat(snapshot.revision())
                .isEqualTo(1L);

        verify(playlistRepository).flush();

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        1L
                )
        );

        verify(eventPublisher, times(2))
                .publishEvent(any(Object.class));
    }

    // =========================================
    // 2. 자동재생 OFF
    // =========================================

    @Test
    void startNext_autoPlaybackDisabled_doesNothing() {

        stubLockedRoom();

        var result = service.startNextIfIdle(
                ROOM_ID,
                0L
        );

        assertThat(result).isEmpty();

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);

        assertThat(room.playbackRevision()).isZero();

        verifyNoInteractions(
                playlistRepository,
                eventPublisher
        );
    }

    // =========================================
    // 3. stale revision
    // =========================================

    @Test
    void startNext_staleRevision_doesNothing() {

        room.enableAutoPlayback();

        stubLockedRoom();

        var result = service.startNextIfIdle(
                ROOM_ID,
                99L
        );

        assertThat(result).isEmpty();

        assertThat(room.playbackRevision()).isZero();

        verifyNoInteractions(
                playlistRepository,
                eventPublisher
        );
    }

    // =========================================
    // 4. 이미 시작된 영상 중복 실행 금지
    // =========================================

    @Test
    void startNext_alreadyPlaying_doesNotStartAgain() {

        room.enableAutoPlayback();

        stubLockedRoom();
        stubNextQueuedItem();

        var first = service.startNextIfIdle(
                ROOM_ID,
                0L
        );

        assertThat(first).isPresent();

        var second = service.startNextIfIdle(
                ROOM_ID,
                1L
        );

        assertThat(second).isEmpty();

        assertThat(room.playbackRevision()).isEqualTo(1L);

        // 두 번째 호출은 다음 영상 조회조차 수행하지 않음
        verify(playlistRepository, times(1))
                .findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                        ROOM_ID,
                        StudyRoomQueueStatus.QUEUED
                );

        // 시작 이벤트도 첫 번째 호출에서만 발행
        verify(eventPublisher, times(2))
                .publishEvent(any(Object.class));
    }

    // =========================================
    // 5. 기존 수동재생을 덮어쓰지 않음
    // =========================================

    @Test
    void startNext_manualPlaybackAlreadyRunning_doesNothing() {

        room.enableAutoPlayback();

        // 기존 수동재생 상태를 가정
        room.startPlayback(
                "aaaaaaaaaaa",
                0L,
                NOW.minusSeconds(5)
        );

        stubLockedRoom();

        var result = service.startNextIfIdle(
                ROOM_ID,
                room.playbackRevision()
        );

        assertThat(result).isEmpty();

        assertThat(room.playbackSnapshot(NOW).videoId())
                .isEqualTo("aaaaaaaaaaa");

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);

        verifyNoInteractions(
                playlistRepository,
                eventPublisher
        );
    }

    // =========================================
    // 6. 대기열이 비어 있는 경우
    // =========================================

    @Test
    void startNext_emptyQueue_doesNothing() {

        room.enableAutoPlayback();

        stubLockedRoom();

        when(playlistRepository
                .findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                        ROOM_ID,
                        StudyRoomQueueStatus.QUEUED
                ))
                .thenReturn(Optional.empty());

        var result = service.startNextIfIdle(
                ROOM_ID,
                0L
        );

        assertThat(result).isEmpty();

        assertThat(room.playbackRevision()).isZero();

        verifyNoInteractions(eventPublisher);
    }
}