package com.notgae.backend.studyroom.service;

import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomOnlineQueuePlaybackServiceTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID = UUID.fromString(
            "11111111-2222-3333-4444-555555555555"
    );

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    StudyRoomQueuePlaybackService queuePlaybackService;

    private StudyRoomOwnerConnectionRegistry registry;
    private StudyRoomOnlineQueuePlaybackService service;

    @BeforeEach
    void setUp() {
        registry = new StudyRoomOwnerConnectionRegistry();

        service = new StudyRoomOnlineQueuePlaybackService(
                roomRepository,
                registry,
                queuePlaybackService
        );
    }

    private void stubOwner() {
        when(roomRepository.findOwnerIdForQueueStart(ROOM_ID))
                .thenReturn(Optional.of(OWNER_ID));
    }

    @Test
    void onlineOwner_startsNextQueuedVideo() {

        stubOwner();
        registry.connected("owner-tab-1", OWNER_ID);

        var started =
                new StudyRoomQueuePlaybackService.QueueStartResult(
                        10L,
                        "abcdefghijk",
                        2L
                );

        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 1L))
                .thenReturn(Optional.of(started));

        var result = service.startNextIfOwnerOnline(
                ROOM_ID,
                1L
        );

        assertThat(result).contains(started);

        verify(queuePlaybackService)
                .startNextIfIdle(ROOM_ID, 1L);
    }

    @Test
    void offlineOwner_doesNotStartVideo() {

        stubOwner();

        var result = service.startNextIfOwnerOnline(
                ROOM_ID,
                0L
        );

        assertThat(result).isEmpty();

        verifyNoInteractions(queuePlaybackService);
    }

    @Test
    void lastTabDisconnected_preventsNextVideo() {

        stubOwner();

        registry.connected("owner-tab-1", OWNER_ID);
        registry.connected("owner-tab-2", OWNER_ID);

        registry.disconnected("owner-tab-1");

        // 아직 다른 탭이 있으므로 허용
        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 0L))
                .thenReturn(Optional.empty());

        service.startNextIfOwnerOnline(ROOM_ID, 0L);

        verify(queuePlaybackService, times(1))
                .startNextIfIdle(ROOM_ID, 0L);

        registry.disconnected("owner-tab-2");

        // 이제 마지막 탭 종료
        assertThat(
                service.startNextIfOwnerOnline(ROOM_ID, 0L)
        ).isEmpty();

        // 추가 호출이 없어야 함
        verify(queuePlaybackService, times(1))
                .startNextIfIdle(ROOM_ID, 0L);
    }

    @Test
    void reconnectedOwner_canStartOnlyWhenDomainAllows() {

        stubOwner();

        registry.connected("tab-1", OWNER_ID);
        registry.disconnected("tab-1");
        registry.connected("tab-2", OWNER_ID);

        // 현재 방이 OWNER_OFFLINE 등의 이유로
        // 자동재생 OFF인 상태를 기존 트랜잭션 서비스가 거부
        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 3L))
                .thenReturn(Optional.empty());

        var result = service.startNextIfOwnerOnline(
                ROOM_ID,
                3L
        );

        assertThat(result).isEmpty();

        // 온라인만으로 재생을 강제로 시작하지 않음
        verify(queuePlaybackService)
                .startNextIfIdle(ROOM_ID, 3L);
    }
}