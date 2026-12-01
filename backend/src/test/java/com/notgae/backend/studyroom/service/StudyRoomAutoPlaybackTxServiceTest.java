
package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStopReason;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.watch.domain.StudyRoomQueueFinalStatus;
import com.notgae.backend.studyroom.watch.service.StudyRoomAutoPlaybackTxService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistFinishService;
import com.notgae.backend.studyroom.watch.service.StudyRoomQueuePlaybackService;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.event.*;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.repository.*;

import static com.notgae.backend.studyroom.service.StudyRoomPlaylistTestFixture.newRoom;
import static com.notgae.backend.studyroom.service.StudyRoomPlaylistTestFixture.newItem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomAutoPlaybackTxServiceTest {

    private static final Long ROOM_ID = 3L;
    private static final Long ITEM_ID = 10L;

    private static final UUID OWNER_ID = UUID.fromString(
            "11111111-2222-3333-4444-555555555555"
    );

    private static final UUID GUEST_ID = UUID.fromString(
            "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
    );

    private static final String VIDEO_ID = "abcdefghijk";

    private static final Instant NOW =
            Instant.parse("2026-11-05T03:00:00Z");

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudyRoomQueuePlaybackService queuePlaybackService;
    @Mock StudyRoomPlaylistFinishService finishService;
    @Mock ApplicationEventPublisher eventPublisher;

    private StudyRoomAutoPlaybackTxService service;
    private StudyRoom room;
    private Member owner;

    @BeforeEach
    void setUp() {

        owner = mock(Member.class);

        lenient().when(owner.getId()).thenReturn(OWNER_ID);

        room = newRoom(
                ROOM_ID,
                owner,
                "자동재생 Revision 테스트",
                "8-6-6-2"
        );

        room.changeWatchEnabled(true);

        service = new StudyRoomAutoPlaybackTxService(
                roomRepository,
                queuePlaybackService,
                finishService,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC),
                roomMemberRepository
        );
    }

    private void stubRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    private void startQueuedItem() {

        StudyRoomPlaylistItem item = newItem(
                room,
                owner,
                ITEM_ID,
                VIDEO_ID,
                0L
        );

        item.setValidatedMetadata(
                120_000L,
                "테스트 영상",
                "테스트 채널"
        );

        Instant startedAt = NOW.minusSeconds(20);

        item.markPlaying(startedAt);
        room.changePlaybackItem(item);
        room.startPlayback(VIDEO_ID, 0L, startedAt);
    }

    @Test
    void start_emptyQueue_incrementsAutoRevisionOnly() {

        stubRoom();

        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 0L))
                .thenReturn(Optional.empty());

        var result = service.start(
                ROOM_ID, OWNER_ID, 0L, 0L
        );

        assertThat(result.autoPlaybackEnabled()).isTrue();
        assertThat(result.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(result.revision()).isZero();
        assertThat(result.autoPlaybackRevision()).isEqualTo(1L);

        verify(queuePlaybackService)
                .startNextIfIdle(ROOM_ID, 0L);

        verify(eventPublisher).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );
    }

    @Test
    void start_pausedItem_restoresPositionAndBothRevisions() {

        startQueuedItem();
        room.pausePlayback(NOW.minusSeconds(5));

        room.disableAutoPlayback(
                StudyRoomPlaybackStopReason.OWNER_OFFLINE
        );

        long oldPlaybackRevision = room.playbackRevision();
        long oldAutoRevision = room.getAutoPlaybackRevision();

        long savedPosition =
                room.playbackSnapshot(NOW).currentPositionMs();

        stubRoom();

        var result = service.start(
                ROOM_ID,
                OWNER_ID,
                oldPlaybackRevision,
                oldAutoRevision
        );

        assertThat(result.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(result.autoPlaybackEnabled()).isTrue();

        assertThat(result.currentPositionMs())
                .isEqualTo(savedPosition);

        assertThat(result.revision())
                .isEqualTo(oldPlaybackRevision + 1);

        assertThat(result.autoPlaybackRevision())
                .isEqualTo(oldAutoRevision + 1);

        assertThat(result.stopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.NONE);

        verifyNoInteractions(queuePlaybackService);

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        oldPlaybackRevision + 1
                )
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );
    }

    @Test
    void stop_playingItem_pausesAndIncrementsBothRevisions() {

        startQueuedItem();
        room.enableAutoPlayback();

        long oldPlaybackRevision = room.playbackRevision();
        long oldAutoRevision = room.getAutoPlaybackRevision();

        stubRoom();

        var result = service.stop(
                ROOM_ID,
                OWNER_ID,
                oldPlaybackRevision,
                oldAutoRevision
        );

        assertThat(result.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(result.currentPositionMs())
                .isEqualTo(20_000L);

        assertThat(result.autoPlaybackEnabled()).isFalse();

        assertThat(result.playbackItemId())
                .isEqualTo(ITEM_ID);

        assertThat(result.revision())
                .isEqualTo(oldPlaybackRevision + 1);

        assertThat(result.autoPlaybackRevision())
                .isEqualTo(oldAutoRevision + 1);

        assertThat(result.stopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.MANUAL);

        verifyNoInteractions(finishService);
    }

    @Test
    void stop_idleRoom_incrementsAutoRevisionOnly() {

        room.enableAutoPlayback();
        stubRoom();

        var result = service.stop(
                ROOM_ID, OWNER_ID, 0L, 1L
        );

        assertThat(result.autoPlaybackEnabled()).isFalse();
        assertThat(result.revision()).isZero();
        assertThat(result.autoPlaybackRevision()).isEqualTo(2L);

        verify(eventPublisher).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void stalePlaybackRevision_returns409() {

        startQueuedItem();
        stubRoom();

        assertThatThrownBy(() ->
                service.start(ROOM_ID, OWNER_ID, 0L, 0L)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        verifyNoInteractions(queuePlaybackService, eventPublisher);
    }

    @Test
    void staleAutoRevision_returns409() {

        room.enableAutoPlayback();
        stubRoom();

        assertThatThrownBy(() ->
                service.stop(ROOM_ID, OWNER_ID, 0L, 0L)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        assertThat(room.isAutoPlaybackEnabled()).isTrue();

        verifyNoInteractions(queuePlaybackService, eventPublisher);
    }

    @Test
    void nonOwner_isForbidden() {

        stubRoom();

        assertThatThrownBy(() ->
                service.start(ROOM_ID, GUEST_ID, 0L, 0L)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(queuePlaybackService, eventPublisher);
    }

    @Test
    void skip_currentItem_keepsAutoRevision() {

        startQueuedItem();
        room.enableAutoPlayback();
        stubRoom();

        long playbackRevision = room.playbackRevision();
        long autoRevision = room.getAutoPlaybackRevision();

        when(finishService.skipCurrent(
                ROOM_ID, OWNER_ID, playbackRevision
        )).thenReturn(
                new StudyRoomPlaylistFinishService.FinishResult(
                        ITEM_ID,
                        StudyRoomQueueFinalStatus.SKIPPED,
                        playbackRevision + 1
                )
        );

        var result = service.skip(
                ROOM_ID,
                OWNER_ID,
                playbackRevision,
                autoRevision
        );

        assertThat(result.skippedItemId()).isEqualTo(ITEM_ID);
        assertThat(result.revision())
                .isEqualTo(playbackRevision + 1);

        assertThat(result.autoPlaybackEnabled()).isTrue();

        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(autoRevision);

        verify(finishService).skipCurrent(
                ROOM_ID, OWNER_ID, playbackRevision
        );

        verifyNoInteractions(queuePlaybackService);
    }

    @Test
    void repeatedStart_doesNotIncreaseAutoRevision() {

        stubRoom();

        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 0L))
                .thenReturn(Optional.empty());

        service.start(ROOM_ID, OWNER_ID, 0L, 0L);
        service.start(ROOM_ID, OWNER_ID, 0L, 1L);

        assertThat(room.getAutoPlaybackRevision()).isEqualTo(1L);

        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );
    }
}
