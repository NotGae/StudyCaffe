package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.*;
import com.notgae.backend.studyroom.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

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
class StudyRoomPlaybackServiceTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private static final UUID GUEST_ID =
            UUID.fromString(
                    "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
            );

    private static final String VIDEO_ID =
            "dQw4w9WgXcQ";

    private static final Instant NOW =
            Instant.parse("2026-10-30T09:00:00Z");

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    StudyRoomMemberRepository roomMemberRepository;

    @Mock
    StudyRoomPlaylistItemRepository playlistRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private StudyRoomPlaybackService service;
    private StudyRoom room;
    private Member owner;

    @BeforeEach
    void setUp() {

        owner = mock(Member.class);

        lenient().when(owner.getId())
                .thenReturn(OWNER_ID);

        room = StudyRoom.builder()
                .owner(owner)
                .name("재생 상태 Service 테스트")
                .description("재생 명령 검증")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(
                room,
                "id",
                ROOM_ID
        );

        Clock fixedClock = Clock.fixed(
                NOW,
                ZoneOffset.UTC
        );

        service = new StudyRoomPlaybackService(
                roomRepository,
                roomMemberRepository,
                playlistRepository,
                eventPublisher,
                fixedClock
        );
    }

    private void stubLockedRoom(UUID memberId) {

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(roomMemberRepository
                .existsByRoomIdAndMemberId(
                        ROOM_ID,
                        memberId
                ))
                .thenReturn(true);
    }

    private void stubReadRoom(UUID memberId) {

        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(roomMemberRepository
                .existsByRoomIdAndMemberId(
                        ROOM_ID,
                        memberId
                ))
                .thenReturn(true);
    }

    private void enableWatch() {
        room.changeWatchEnabled(true);
    }

    private void stubPlaylistItem(long itemId) {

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
                itemId
        );

        when(playlistRepository.findByIdAndRoom_Id(
                itemId,
                ROOM_ID
        )).thenReturn(Optional.of(item));
    }

    private void assertHttpStatus(
            Throwable throwable,
            HttpStatus expected
    ) {
        assertThat(throwable)
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(expected)
                );
    }

    // =========================================
    // 1. 가입 회원은 재생 상태 조회 가능
    // =========================================

    @Test
    void getPlayback_joinedMemberCanRead() {

        stubReadRoom(GUEST_ID);

        var response = service.getPlayback(
                ROOM_ID,
                GUEST_ID
        );

        assertThat(response.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(response.revision()).isZero();

        assertThat(response.serverTime())
                .isEqualTo(NOW);
    }

    // =========================================
    // 2. 비가입자는 조회 불가
    // =========================================

    @Test
    void getPlayback_nonMember_isForbidden() {

        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(room));

        assertThatThrownBy(
                () -> service.getPlayback(
                        ROOM_ID,
                        GUEST_ID
                )
        ).satisfies(ex ->
                assertHttpStatus(ex, HttpStatus.FORBIDDEN)
        );
    }

    // =========================================
    // 3. 방장도 OFF 상태에서 재생 불가
    // =========================================

    @Test
    void play_whenWatchDisabled_isForbidden() {

        stubLockedRoom(OWNER_ID);

        assertThatThrownBy(
                () -> service.play(
                        ROOM_ID,
                        OWNER_ID,
                        new PlayRequest(12L, 0L),
                        0L
                )
        ).satisfies(ex ->
                assertHttpStatus(ex, HttpStatus.FORBIDDEN)
        );

        verifyNoInteractions(playlistRepository);

        verifyNoInteractions(eventPublisher);
    }

    // =========================================
    // 4. 일반 회원은 재생 제어 불가
    // =========================================

    @Test
    void play_nonOwner_isForbidden() {

        enableWatch();
        stubLockedRoom(GUEST_ID);

        assertThatThrownBy(
                () -> service.play(
                        ROOM_ID,
                        GUEST_ID,
                        new PlayRequest(12L, 0L),
                        0L
                )
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(playlistRepository);
    }

    // =========================================
    // 5. 재생목록 영상만 재생 가능
    // =========================================

    @Test
    void play_queuedItem_cannotBypassAutoPlayback() {

        enableWatch();
        stubLockedRoom(OWNER_ID);
        stubPlaylistItem(12L);

        assertThatThrownBy(() ->
                service.play(
                        ROOM_ID,
                        OWNER_ID,
                        new PlayRequest(12L, 30_000L),
                        0L
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        assertThat(room.playbackSnapshot(NOW).status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(room.playbackRevision()).isZero();

        verifyNoInteractions(eventPublisher);
    }

    // =========================================
    // 6. 재생목록에 없는 항목 거부
    // =========================================

    @Test
    void play_missingPlaylistItem_isNotFound() {

        enableWatch();
        stubLockedRoom(OWNER_ID);

        when(playlistRepository.findByIdAndRoom_Id(
                99L,
                ROOM_ID
        )).thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> service.play(
                        ROOM_ID,
                        OWNER_ID,
                        new PlayRequest(99L, 0L),
                        0L
                )
        ).satisfies(ex ->
                assertHttpStatus(ex, HttpStatus.NOT_FOUND)
        );

        assertThat(
                room.playbackSnapshot(NOW).revision()
        ).isZero();
    }

    // =========================================
    // 7. 일시정지와 재개
    // =========================================

    @Test
    void pauseAndResume_preservesPosition() {

        enableWatch();
        stubLockedRoom(OWNER_ID);

        room.startPlayback(
                VIDEO_ID,
                30_000L,
                NOW.minusSeconds(10)
        );

        var paused = service.pause(
                ROOM_ID,
                OWNER_ID,
                room.playbackRevision()
        );

        assertThat(paused.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(paused.currentPositionMs())
                .isEqualTo(40_000L);

        assertThat(paused.revision()).isEqualTo(2L);

        var resumed = service.resume(
                ROOM_ID,
                OWNER_ID,
                paused.revision()
        );

        assertThat(resumed.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(resumed.basePositionMs())
                .isEqualTo(40_000L);

        assertThat(resumed.revision()).isEqualTo(3L);
    }

    // =========================================
    // 8. 일시정지 상태에서 탐색
    // =========================================

    @Test
    void seekWhilePaused_preservesPauseState() {

        enableWatch();
        stubLockedRoom(OWNER_ID);

        room.startPlayback(
                VIDEO_ID,
                0L,
                NOW
        );

        room.pausePlayback(NOW);

        var response = service.seek(
                ROOM_ID,
                OWNER_ID,
                new SeekRequest(120_000L),
                room.playbackRevision()
        );

        assertThat(response.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(response.currentPositionMs())
                .isEqualTo(120_000L);

        assertThat(response.anchorAt()).isNull();
    }

    // =========================================
    // 9. 정지
    // =========================================

    @Test
    void stop_clearsPlaybackState() {

        enableWatch();
        stubLockedRoom(OWNER_ID);

        room.startPlayback(
                VIDEO_ID,
                30_000L,
                NOW
        );

        var response = service.stop(
                ROOM_ID,
                OWNER_ID,
                room.playbackRevision()
        );

        assertThat(response.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(response.videoId()).isNull();
        assertThat(response.currentPositionMs()).isZero();
        assertThat(response.revision()).isEqualTo(2L);

        // 반복 정지는 성공하지만 revision은 그대로
        var repeated = service.stop(
                ROOM_ID,
                OWNER_ID,
                response.revision()
        );

        assertThat(repeated.revision()).isEqualTo(2L);

        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        2L
                )
        );
    }

    // =========================================
    // 10. 잘못된 상태 전환
    // =========================================

    @Test
    void pauseWhenStopped_isConflict() {

        enableWatch();
        stubLockedRoom(OWNER_ID);

        assertThatThrownBy(
                () -> service.pause(
                        ROOM_ID,
                        OWNER_ID,
                        0L
                )
        ).satisfies(ex ->
                assertHttpStatus(ex, HttpStatus.CONFLICT)
        );
    }

    // =========================================
    // 11. 잘못된 재생 위치
    // =========================================

    @Test
    void seekNegativePosition_isBadRequest() {

        assertThatThrownBy(
                () -> service.seek(
                        ROOM_ID,
                        OWNER_ID,
                        new SeekRequest(-1L),
                        0L
                )
        ).satisfies(ex ->
                assertHttpStatus(ex, HttpStatus.BAD_REQUEST)
        );

        verifyNoInteractions(roomRepository);
    }
}