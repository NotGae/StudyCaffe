package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.event.*;

import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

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
class StudyRoomStartupRecoveryTxServiceTest {

    private static final Long ROOM_ID = 3L;

    private static final String VIDEO_ID = "abcdefghijk";

    private static final Instant NOW =
            Instant.parse("2026-11-05T03:00:00Z");

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private StudyRoomStartupRecoveryTxService service;
    private StudyRoom room;

    @BeforeEach
    void setUp() {

        room = StudyRoom.builder()
                .owner(mock(Member.class))
                .name("복구 서비스 테스트")
                .description("8-6-6-3")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(room, "id", ROOM_ID);
        room.changeWatchEnabled(true);

        service = new StudyRoomStartupRecoveryTxService(
                roomRepository,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void stubRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    @Test
    void playing_publishesBothEventsOnce() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                10_000L,
                NOW.minusSeconds(60)
        );

        long oldPlaybackRevision = room.playbackRevision();

        stubRoom();

        assertThat(service.recoverOne(ROOM_ID)).isTrue();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(room.playbackSnapshot(NOW)
                .currentPositionMs())
                .isEqualTo(10_000L);

        verify(eventPublisher).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(
                        ROOM_ID
                )
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        oldPlaybackRevision + 1
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void pausedWithAutoEnabled_publishesOnlySettingsEvent() {

        room.enableAutoPlayback();

        room.startPlayback(VIDEO_ID, 0L, NOW);
        room.pausePlayback(NOW);

        stubRoom();

        long revision = room.playbackRevision();

        assertThat(service.recoverOne(ROOM_ID)).isTrue();

        assertThat(room.playbackRevision())
                .isEqualTo(revision);

        verify(eventPublisher).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(
                        ROOM_ID
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void repeatedRecovery_doesNotPublishDuplicateEvents() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                10_000L,
                NOW.minusSeconds(30)
        );

        stubRoom();

        assertThat(service.recoverOne(ROOM_ID)).isTrue();
        assertThat(service.recoverOne(ROOM_ID)).isFalse();

        verify(eventPublisher, times(1)).publishEvent(
                any(StudyRoomPlaybackChangedEvent.class)
        );

        verify(eventPublisher, times(1)).publishEvent(
                any(StudyRoomAutoPlaybackSettingsChangedEvent.class)
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void missingRoom_isIgnored() {

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.empty());

        assertThat(service.recoverOne(ROOM_ID)).isFalse();

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void closedRoom_isIgnored() {

        room.close();
        stubRoom();

        assertThat(service.recoverOne(ROOM_ID)).isFalse();

        verifyNoInteractions(eventPublisher);
    }
}