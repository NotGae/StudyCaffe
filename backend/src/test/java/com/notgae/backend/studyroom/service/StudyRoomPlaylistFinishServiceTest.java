package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;

import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;

import static com.notgae.backend.studyroom.service.StudyRoomPlaylistTestFixture.newRoom;
import static com.notgae.backend.studyroom.service.StudyRoomPlaylistTestFixture.newItem;

import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomPlaylistFinishServiceTest {

    private static final Long ROOM_ID = 3L;
    private static final Long ITEM_ID = 10L;

    private static final UUID OWNER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private static final String VIDEO_ID =
            "dQw4w9WgXcQ";

    private static final Instant NOW =
            Instant.parse("2026-11-04T04:00:00Z");

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    StudyRoomMemberRepository roomMemberRepository;

    @Mock
    StudyRoomPlaylistItemRepository playlistRepository;

    @Mock
    StudyRoomPlaylistHistoryRepository historyRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private StudyRoomPlaylistFinishService service;

    private StudyRoom room;
    private StudyRoomPlaylistItem item;

    @BeforeEach
    void setUp() {

        Member owner = mock(Member.class);

        lenient().when(owner.getId())
                .thenReturn(OWNER_ID);

        room = newRoom(
                ROOM_ID,
                owner,
                "영상 종료 처리 테스트",
                "이력 및 revision 검증"
        );

        room.changeWatchEnabled(true);

        item = newItem(
                room,
                owner,
                ITEM_ID,
                VIDEO_ID,
                0L
        );

        // JPA Auditing으로 저장되는 createdAt 시각 재현
        ReflectionTestUtils.setField(
                item,
                "createdAt",
                NOW.minusSeconds(300)
        );

        item.setValidatedMetadata(
                120_000L,
                "테스트 영상",
                "테스트 채널"
        );

        service = new StudyRoomPlaylistFinishService(
                roomRepository,
                roomMemberRepository,
                playlistRepository,
                historyRepository,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void stubLockedRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    private void startCurrent(long elapsedSeconds) {

        Instant startedAt =
                NOW.minusSeconds(elapsedSeconds);

        item.markPlaying(startedAt);

        room.changePlaybackItem(item);

        room.startPlayback(
                VIDEO_ID,
                0L,
                startedAt
        );
    }

    // =========================================
    // 1. 영상 길이에 도달하면 완료
    // =========================================

    @Test
    void completed_elapsedVideo_movesToHistory() {

        // given
        startCurrent(130);
        stubLockedRoom();

        long expectedRevision = room.playbackRevision();

        // when
        var result = service.completeIfElapsed(
                ROOM_ID,
                expectedRevision
        );

        // then
        assertThat(result).isPresent();

        var finished = result.orElseThrow();

        assertThat(finished.itemId()).isEqualTo(ITEM_ID);

        assertThat(finished.finalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        assertThat(finished.revision())
                .isEqualTo(expectedRevision + 1);

        ArgumentCaptor<StudyRoomPlaylistHistory> captor =
                ArgumentCaptor.forClass(
                        StudyRoomPlaylistHistory.class
                );

        verify(historyRepository)
                .saveAndFlush(captor.capture());

        StudyRoomPlaylistHistory history =
                captor.getValue();

        assertThat(history.getOriginalItemId())
                .isEqualTo(ITEM_ID);

        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        assertThat(history.getFinishedAt())
                .isEqualTo(NOW);

        assertThat(room.getPlaybackItem()).isNull();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(room.playbackRevision())
                .isEqualTo(expectedRevision + 1);

        verify(roomRepository).flush();

        verify(playlistRepository).delete(item);
        verify(playlistRepository).flush();

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        expectedRevision + 1
                )
        );

        verifyNoMoreInteractions(eventPublisher);

        // 이력 저장 -> FK 해제 Flush -> 삭제 -> Flush -> 이벤트 순서
        var ordered = inOrder(
                historyRepository,
                roomRepository,
                playlistRepository,
                eventPublisher
        );

        ordered.verify(historyRepository)
                .saveAndFlush(any(StudyRoomPlaylistHistory.class));

        ordered.verify(roomRepository).flush();

        ordered.verify(playlistRepository).delete(item);
        ordered.verify(playlistRepository).flush();

        ordered.verify(eventPublisher).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );

        ordered.verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        expectedRevision + 1
                )
        );
    }

    // =========================================
    // 2. 영상 길이에 도달하지 않으면 완료 금지
    // =========================================

    @Test
    void completed_notElapsed_doesNothing() {

        startCurrent(30);
        stubLockedRoom();

        var result = service.completeIfElapsed(
                ROOM_ID,
                room.playbackRevision()
        );

        assertThat(result).isEmpty();

        assertThat(room.getPlaybackItem()).isSameAs(item);

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        verifyNoInteractions(
                historyRepository,
                eventPublisher
        );

        verify(playlistRepository, never()).delete(any());
    }

    // =========================================
    // 3. PAUSED 상태에서는 자동 완료 금지
    // =========================================

    @Test
    void completed_pausedVideo_doesNothing() {

        startCurrent(130);

        room.pausePlayback(
                NOW.minusSeconds(10)
        );

        stubLockedRoom();

        var result = service.completeIfElapsed(
                ROOM_ID,
                room.playbackRevision()
        );

        assertThat(result).isEmpty();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        verifyNoInteractions(
                historyRepository,
                eventPublisher
        );

        verify(playlistRepository, never()).delete(any());
    }

    // =========================================
    // 4. 오래된 revision이면 완료하지 않음
    // =========================================

    @Test
    void completed_staleRevision_doesNothing() {

        startCurrent(130);
        stubLockedRoom();

        var result = service.completeIfElapsed(
                ROOM_ID,
                0L
        );

        assertThat(result).isEmpty();

        verifyNoInteractions(
                historyRepository,
                playlistRepository,
                eventPublisher
        );
    }

    // =========================================
    // 5. 방장의 영상 건너뛰기
    // =========================================

    @Test
    void skip_owner_movesCurrentVideoToHistory() {

        startCurrent(30);
        stubLockedRoom();

        when(roomMemberRepository.existsByRoomIdAndMemberId(
                ROOM_ID,
                OWNER_ID
        )).thenReturn(true);

        long expectedRevision = room.playbackRevision();

        var result = service.skipCurrent(
                ROOM_ID,
                OWNER_ID,
                expectedRevision
        );

        assertThat(result.finalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);

        assertThat(result.revision())
                .isEqualTo(expectedRevision + 1);

        ArgumentCaptor<StudyRoomPlaylistHistory> captor =
                ArgumentCaptor.forClass(
                        StudyRoomPlaylistHistory.class
                );

        verify(historyRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);

        assertThat(room.getPlaybackItem()).isNull();

        verify(playlistRepository).delete(item);
    }

    // =========================================
    // 6. 방장의 stale 건너뛰기 요청 차단
    // =========================================

    @Test
    void skip_staleRevision_returns409() {

        startCurrent(30);
        stubLockedRoom();

        when(roomMemberRepository.existsByRoomIdAndMemberId(
                ROOM_ID,
                OWNER_ID
        )).thenReturn(true);

        assertThatThrownBy(() ->
                service.skipCurrent(
                        ROOM_ID,
                        OWNER_ID,
                        0L
                )
        )
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT)
                );

        verifyNoInteractions(
                historyRepository,
                playlistRepository,
                eventPublisher
        );
    }

    // =========================================
    // 7. 서버 검증으로 대기 영상 실패
    // =========================================

    @Test
    void failed_queuedItem_createsHistoryOnly() {

        stubLockedRoom();

        when(playlistRepository.findByIdAndRoom_Id(
                ITEM_ID,
                ROOM_ID
        )).thenReturn(Optional.of(item));

        var result = service.failQueued(
                ROOM_ID,
                ITEM_ID,
                "VIDEO_NOT_EMBEDDABLE"
        );

        assertThat(result.finalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.FAILED);

        assertThat(result.revision()).isZero();

        ArgumentCaptor<StudyRoomPlaylistHistory> captor =
                ArgumentCaptor.forClass(
                        StudyRoomPlaylistHistory.class
                );

        verify(historyRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.FAILED);

        assertThat(captor.getValue().getFailureReason())
                .isEqualTo("VIDEO_NOT_EMBEDDABLE");

        assertThat(captor.getValue().getStartedAt()).isNull();

        verify(playlistRepository).delete(item);

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );

        verifyNoMoreInteractions(eventPublisher);

        // 대기 영상은 방의 재생 FK를 변경하지 않는다.
        verify(roomRepository, never()).flush();

        // 이력 저장 -> 활성 대기열 삭제 -> Flush -> 이벤트
        var ordered = inOrder(
                historyRepository,
                playlistRepository,
                eventPublisher
        );

        ordered.verify(historyRepository)
                .saveAndFlush(any(StudyRoomPlaylistHistory.class));

        ordered.verify(playlistRepository).delete(item);
        ordered.verify(playlistRepository).flush();

        ordered.verify(eventPublisher).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );
    }

    // =========================================
    // 8. 현재 재생 영상의 서버 검증 실패
    // =========================================

    @Test
    void failed_currentItem_createsHistoryAndStopsPlayback() {

        startCurrent(30);
        stubLockedRoom();

        long expectedRevision = room.playbackRevision();

        var result = service.failCurrent(
                ROOM_ID,
                expectedRevision,
                "VIDEO_UNAVAILABLE"
        );

        assertThat(result).isPresent();

        assertThat(result.orElseThrow().finalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.FAILED);

        assertThat(room.getPlaybackItem()).isNull();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        ArgumentCaptor<StudyRoomPlaylistHistory> captor =
                ArgumentCaptor.forClass(
                        StudyRoomPlaylistHistory.class
                );

        verify(historyRepository)
                .saveAndFlush(captor.capture());

        assertThat(captor.getValue().getFailureReason())
                .isEqualTo("VIDEO_UNAVAILABLE");

        verify(playlistRepository).delete(item);

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        expectedRevision + 1
                )
        );
    }
}