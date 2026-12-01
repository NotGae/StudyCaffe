
package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.service.StudyRoomAutoPlaybackControlService;
import com.notgae.backend.studyroom.watch.service.StudyRoomAutoPlaybackTxService;
import com.notgae.backend.studyroom.watch.service.StudyRoomQueuePlaybackService;

import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.watch.dto.StudyRoomAutoPlaybackResponse;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomAutoPlaybackControlServiceTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID = UUID.fromString(
            "11111111-2222-3333-4444-555555555555"
    );

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomAutoPlaybackTxService txService;
    @Mock StudyRoomQueuePlaybackService queuePlaybackService;

    private StudyRoomOwnerConnectionRegistry registry;
    private StudyRoomAutoPlaybackControlService service;

    @BeforeEach
    void setUp() {

        registry = new StudyRoomOwnerConnectionRegistry();

        service = new StudyRoomAutoPlaybackControlService(
                roomRepository,
                registry,
                txService,
                queuePlaybackService
        );
    }

    private void stubOwner() {
        when(roomRepository.findOwnerIdForQueueStart(ROOM_ID))
                .thenReturn(Optional.of(OWNER_ID));
    }

    @Test
    void start_onlineOwner_passesBothRevisions() {

        stubOwner();
        registry.connected("owner-tab", OWNER_ID);

        StudyRoomAutoPlaybackResponse response =
                mock(StudyRoomAutoPlaybackResponse.class);

        when(txService.start(ROOM_ID, OWNER_ID, 1L, 2L))
                .thenReturn(response);

        assertThat(service.start(
                ROOM_ID, OWNER_ID, 1L, 2L
        )).isSameAs(response);

        verify(txService).start(ROOM_ID, OWNER_ID, 1L, 2L);
    }

    @Test
    void offlineOwner_returns409() {

        stubOwner();

        assertThatThrownBy(() ->
                service.start(ROOM_ID, OWNER_ID, 0L, 0L)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        verifyNoInteractions(txService, queuePlaybackService);
    }

    @Test
    void stop_lastTabDisconnected_returns409() {

        stubOwner();

        registry.connected("tab-1", OWNER_ID);
        registry.connected("tab-2", OWNER_ID);

        registry.disconnected("tab-1");
        registry.disconnected("tab-2");

        assertThatThrownBy(() ->
                service.stop(ROOM_ID, OWNER_ID, 1L, 1L)
        ).isInstanceOf(ResponseStatusException.class);

        verifyNoInteractions(txService);
    }

    @Test
    void skip_autoDisabled_doesNotStartNextVideo() {

        stubOwner();
        registry.connected("owner-tab", OWNER_ID);

        when(txService.skip(ROOM_ID, OWNER_ID, 1L, 2L))
                .thenReturn(
                        new StudyRoomAutoPlaybackTxService.FinishCommandResult(
                                10L, 2L, false
                        )
                );

        service.skip(ROOM_ID, OWNER_ID, 1L, 2L);

        verify(queuePlaybackService, never())
                .startNextIfIdle(anyLong(), anyLong());

        verify(txService).get(ROOM_ID, OWNER_ID);
    }

    @Test
    void skip_autoEnabled_startsNextWithNewPlaybackRevision() {

        stubOwner();
        registry.connected("owner-tab", OWNER_ID);

        when(txService.skip(ROOM_ID, OWNER_ID, 1L, 2L))
                .thenReturn(
                        new StudyRoomAutoPlaybackTxService.FinishCommandResult(
                                10L, 2L, true
                        )
                );

        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 2L))
                .thenReturn(Optional.empty());

        service.skip(ROOM_ID, OWNER_ID, 1L, 2L);

        verify(queuePlaybackService)
                .startNextIfIdle(ROOM_ID, 2L);

        verify(txService).get(ROOM_ID, OWNER_ID);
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

        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 0L))
                .thenReturn(Optional.empty());

        service.startNextIfOwnerOnline(ROOM_ID, 0L);

        verify(queuePlaybackService, times(1))
                .startNextIfIdle(ROOM_ID, 0L);

        registry.disconnected("owner-tab-2");

        assertThat(
                service.startNextIfOwnerOnline(ROOM_ID, 0L)
        ).isEmpty();

        verify(queuePlaybackService, times(1))
                .startNextIfIdle(ROOM_ID, 0L);
    }

    @Test
    void reconnectedOwner_canStartOnlyWhenDomainAllows() {
        stubOwner();

        registry.connected("tab-1", OWNER_ID);
        registry.disconnected("tab-1");
        registry.connected("tab-2", OWNER_ID);

        // 온라인 상태만으로 자동재생을 강제하지 않는다.
        when(queuePlaybackService.startNextIfIdle(ROOM_ID, 3L))
                .thenReturn(Optional.empty());

        var result = service.startNextIfOwnerOnline(
                ROOM_ID,
                3L
        );

        assertThat(result).isEmpty();

        verify(queuePlaybackService)
                .startNextIfIdle(ROOM_ID, 3L);
    }
}
