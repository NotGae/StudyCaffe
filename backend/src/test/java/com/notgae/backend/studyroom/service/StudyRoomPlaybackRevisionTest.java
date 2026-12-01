package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.watch.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackService;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaybackRequests.*;
import com.notgae.backend.studyroom.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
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
class StudyRoomPlaybackRevisionTest {

    private static final long ROOM_ID = 3L;

    private static final UUID OWNER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private static final String VIDEO_ID =
            "dQw4w9WgXcQ";

    private static final Instant NOW =
            Instant.parse("2026-11-02T00:00:00Z");

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudyRoomPlaylistItemRepository playlistRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    private StudyRoomPlaybackService service;
    private StudyRoom room;

    @BeforeEach
    void setUp() {
        Member owner = mock(Member.class);
        when(owner.getId()).thenReturn(OWNER_ID);

        room = StudyRoom.builder()
                .owner(owner)
                .name("revision 테스트")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(room, "id", ROOM_ID);

        room.changeWatchEnabled(true);

        service = new StudyRoomPlaybackService(
                roomRepository,
                roomMemberRepository,
                playlistRepository,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void allowOwner() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(roomMemberRepository.existsByRoomIdAndMemberId(
                ROOM_ID, OWNER_ID
        )).thenReturn(true);
    }

    @Test
    void stalePause_isRejectedWithoutStateChange() {
        allowOwner();

        // 기존 상태: PLAYING rev=1
        room.startPlayback(VIDEO_ID, 0L, NOW);

        assertThatThrownBy(
                () -> service.pause(ROOM_ID, OWNER_ID, 0L)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(409)
        );

        var snapshot = room.playbackSnapshot(NOW);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(snapshot.revision()).isEqualTo(1L);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void currentRevision_allowsPause() {
        allowOwner();

        room.startPlayback(VIDEO_ID, 0L, NOW);

        var result = service.pause(
                ROOM_ID,
                OWNER_ID,
                1L
        );

        assertThat(result.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(result.revision()).isEqualTo(2L);

        verify(eventPublisher).publishEvent(
                new com.notgae.backend.realtime.event
                        .StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        2L
                )
        );
    }

    @Test
    void staleSeek_cannotOverwritePausedPosition() {
        allowOwner();

        room.startPlayback(VIDEO_ID, 10_000L, NOW);
        room.pausePlayback(NOW);

        // 현재 rev=2, 오래된 요청은 rev=1
        assertThatThrownBy(
                () -> service.seek(
                        ROOM_ID,
                        OWNER_ID,
                        new SeekRequest(100_000L),
                        1L
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(409)
        );

        var snapshot = room.playbackSnapshot(NOW);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(10_000L);

        assertThat(snapshot.revision()).isEqualTo(2L);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void repeatedStopWithCurrentRevision_isIdempotent() {
        allowOwner();

        var result = service.stop(
                ROOM_ID,
                OWNER_ID,
                0L
        );

        assertThat(result.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(result.revision()).isZero();

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void negativeExpectedRevision_isBadRequest() {
        allowOwner();

        assertThatThrownBy(
                () -> service.stop(
                        ROOM_ID,
                        OWNER_ID,
                        -1L
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(400)
        );

        verifyNoInteractions(eventPublisher);
    }
}