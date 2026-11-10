
package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomOwnerOfflineTxServiceTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID = UUID.fromString(
            "11111111-2222-3333-4444-555555555555"
    );

    private static final UUID GUEST_ID = UUID.fromString(
            "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
    );

    private static final String VIDEO_ID = "dQw4w9WgXcQ";

    private static final Instant NOW =
            Instant.parse("2026-11-04T09:00:00Z");

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private StudyRoomOwnerOfflineTxService service;
    private StudyRoom room;

    @BeforeEach
    void setUp() {

        Member owner = mock(Member.class);

        lenient().when(owner.getId()).thenReturn(OWNER_ID);

        room = StudyRoom.builder()
                .owner(owner)
                .name("방장 이탈 테스트")
                .description("재생 위치 보존")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(room, "id", ROOM_ID);

        room.changeWatchEnabled(true);

        service = new StudyRoomOwnerOfflineTxService(
                roomRepository,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void stubRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    private void startPlayback() {

        room.enableAutoPlayback();

        room.startPlayback(
                VIDEO_ID,
                10_000L,
                NOW.minusSeconds(5)
        );
    }

    @Test
    void playing_pausesAndPreservesPosition() {

        startPlayback();
        stubRoom();

        long beforeRevision = room.playbackRevision();

        boolean changed = service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        );

        assertThat(changed).isTrue();

        var snapshot = room.playbackSnapshot(NOW);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(15_000L);

        assertThat(snapshot.videoId())
                .isEqualTo(VIDEO_ID);

        assertThat(snapshot.anchorAt()).isNull();

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.getPlaybackStopReason())
                .isEqualTo(
                        StudyRoomPlaybackStopReason.OWNER_OFFLINE
                );

        assertThat(room.playbackRevision())
                .isEqualTo(beforeRevision + 1);

        // 자동재생 설정 변경 이벤트
        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );

        // 실제 재생 상태 변경 이벤트
        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        beforeRevision + 1
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void paused_disablesAutoWithoutChangingPlaybackRevision() {

        startPlayback();

        room.pausePlayback(NOW.minusSeconds(2));

        long beforePosition =
                room.playbackSnapshot(NOW).currentPositionMs();

        long beforeRevision = room.playbackRevision();

        stubRoom();

        boolean changed = service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        );

        assertThat(changed).isTrue();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(room.playbackSnapshot(NOW).currentPositionMs())
                .isEqualTo(beforePosition);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.playbackRevision())
                .isEqualTo(beforeRevision);

        assertThat(room.getPlaybackStopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.OWNER_OFFLINE);

        // 자동재생 설정만 변경
        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );

        // 재생 상태는 이미 PAUSED이므로 변경 이벤트 없음
        verify(eventPublisher, never()).publishEvent(
                any(StudyRoomPlaybackChangedEvent.class)
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void stopped_disablesAutoWithoutStartingPlayback() {

        room.enableAutoPlayback();
        stubRoom();

        boolean changed = service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        );

        assertThat(changed).isTrue();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.playbackRevision()).isZero();

        // 자동재생 설정만 변경
        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );

        // 재생 상태는 이미 PAUSED이므로 변경 이벤트 없음
        verify(eventPublisher, never()).publishEvent(
                any(StudyRoomPlaybackChangedEvent.class)
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void alreadyDisabledAndPaused_isNoOp() {

        room.startPlayback(
                VIDEO_ID,
                0L,
                NOW.minusSeconds(5)
        );

        room.pausePlayback(NOW);

        long beforeRevision = room.playbackRevision();

        stubRoom();

        boolean changed = service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        );

        assertThat(changed).isFalse();

        assertThat(room.playbackRevision())
                .isEqualTo(beforeRevision);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void repeatedOfflinePause_isIdempotent() {

        startPlayback();
        stubRoom();

        // 첫 호출 이전 revision 저장
        long beforeRevision = room.playbackRevision();

        // 첫 호출: 실제 상태 변경 발생
        assertThat(service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        )).isTrue();

        long revision = room.playbackRevision();

        assertThat(revision)
                .isEqualTo(beforeRevision + 1);

        // 두 번째 호출: 이미 처리되었으므로 No-Op
        assertThat(service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        )).isFalse();

        // revision이 추가로 증가하지 않아야 함
        assertThat(room.playbackRevision())
                .isEqualTo(revision);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        // 두 번 호출해도 자동재생 설정 변경 이벤트는 1회
        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(ROOM_ID)
        );

        // 재생 상태 변경 이벤트도 1회
        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        revision
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void nonOwner_doesNotChangePlayback() {

        startPlayback();
        stubRoom();

        long beforeRevision = room.playbackRevision();

        assertThat(service.pauseForOwnerOffline(
                ROOM_ID,
                GUEST_ID
        )).isFalse();

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(room.isAutoPlaybackEnabled()).isTrue();

        assertThat(room.playbackRevision())
                .isEqualTo(beforeRevision);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void missingRoom_isIgnored() {

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.empty());

        assertThat(service.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        )).isFalse();

        verifyNoInteractions(eventPublisher);
    }
}
