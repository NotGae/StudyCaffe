package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.ItemResponse;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * StudyRoomPlaylistAddTxService의 실제 사전 검사 및 락 내부 최종 검증.
 * DB 락/트랜잭션/쿨다운 SQL 자체는 통합 테스트에서 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class StudyRoomPlaylistAddTxServiceTest {

    private static final Long ROOM_ID = 3L;
    private static final UUID OWNER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID MEMBER_ID =
            UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
    private static final String VIDEO_ID = "dQw4w9WgXcQ";
    private static final Instant NOW = Instant.parse("2026-11-03T06:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final ValidatedYoutubeVideo VIDEO = new ValidatedYoutubeVideo(
            VIDEO_ID, "검증된 영상", "테스트 채널", 120_000L
    );

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudyRoomPlaylistItemRepository playlistRepository;
    @Mock MemberRepository memberRepository;
    @Mock StudyRoomVideoRequestLimiter requestLimiter;
    @Mock ApplicationEventPublisher eventPublisher;

    private StudyRoomPlaylistAddTxService service;
    private StudyRoom room;
    private Member member;

    @BeforeEach
    void setUp() {
        Member owner = mock(Member.class);
        member = mock(Member.class);

        room = StudyRoom.builder()
                .owner(owner)
                .name("영상 신청 테스트룸")
                .description("FIFO 등록 단위 테스트")
                .capacity(5)
                .build();
        ReflectionTestUtils.setField(room, "id", ROOM_ID);

        service = new StudyRoomPlaylistAddTxService(
                roomRepository,
                roomMemberRepository,
                playlistRepository,
                memberRepository,
                requestLimiter,
                eventPublisher,
                FIXED_CLOCK
        );
    }

    private void stubPreflightRoom() {
        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    private void stubLockedRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
    }

    private void stubJoined(UUID requesterId) {
        when(roomMemberRepository.existsByRoomIdAndMemberId(
                ROOM_ID, requesterId
        )).thenReturn(true);
    }

    /** 실제 영속화는 하지 않고 saveAndFlush의 반환 엔티티만 시뮬레이션한다. */
    private void stubSaveWithId(long itemId) {
        when(playlistRepository.saveAndFlush(any(StudyRoomPlaylistItem.class)))
                .thenAnswer(invocation -> {
                    StudyRoomPlaylistItem item = invocation.getArgument(0);
                    ReflectionTestUtils.setField(item, "id", itemId);
                    return item;
                });
    }

    // =====================================================
    // 1. 외부 YouTube API 호출 전 사전 검사 (preflight)
    // =====================================================

    @Test
    void preflight_roomNotFound_isRejected() {
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode())
                                .isEqualTo(ErrorCode.ROOM_NOT_FOUND));

        verifyNoInteractions(requestLimiter, playlistRepository);
    }

    @Test
    void preflight_closedRoom_isRejected() {
        room.close();
        stubPreflightRoom();

        assertThatThrownBy(() -> service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode())
                                .isEqualTo(ErrorCode.ROOM_NOT_ACTIVE));

        verifyNoInteractions(requestLimiter, playlistRepository);
    }

    @Test
    void preflight_notJoined_returns403() {
        stubPreflightRoom();
        room.changeWatchEnabled(true);
        // 회원 저장소는 별도 Stub이 없으면 false를 반환한다.

        assertThatThrownBy(() -> service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verify(roomMemberRepository).existsByRoomIdAndMemberId(ROOM_ID, MEMBER_ID);
        verifyNoInteractions(playlistRepository, requestLimiter);
    }

    @Test
    void preflight_watchDisabled_returns403() {
        stubPreflightRoom();
        stubJoined(MEMBER_ID);
        // room.isWatchEnabled() 기본값 false

        assertThatThrownBy(() -> service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verifyNoInteractions(playlistRepository, requestLimiter);
    }

    @Test
    void preflight_ownerIsAlsoRejectedWhenWatchDisabled() {
        stubPreflightRoom();
        stubJoined(OWNER_ID);

        assertThatThrownBy(() -> service.preflight(ROOM_ID, OWNER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verifyNoInteractions(playlistRepository, requestLimiter);
    }

    @Test
    void preflight_duplicateVideo_returns409() {
        stubPreflightRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        when(playlistRepository.existsByRoom_IdAndVideoId(ROOM_ID, VIDEO_ID))
                .thenReturn(true);

        assertThatThrownBy(() -> service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT));

        verifyNoInteractions(requestLimiter);
    }

    @Test
    void preflight_validRequest_checksLimiterAtClockTime() {
        stubPreflightRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);

        service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);

        verify(playlistRepository).existsByRoom_IdAndVideoId(ROOM_ID, VIDEO_ID);
        verify(requestLimiter).validatePreflight(room, MEMBER_ID, NOW);
        verify(playlistRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void preflight_limiterRejected_propagates429() {
        stubPreflightRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        doThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS, "연속 신청 제한"
        )).when(requestLimiter).validatePreflight(room, MEMBER_ID, NOW);

        assertThatThrownBy(() -> service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        verify(playlistRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    // =====================================================
    // 2. 락 내부 재검증 및 대기열 등록 (addValidated)
    // =====================================================

    @Test
    void addValidated_roomNotFound_isRejected() {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode())
                                .isEqualTo(ErrorCode.ROOM_NOT_FOUND));

        verifyNoInteractions(playlistRepository, requestLimiter, eventPublisher);
    }

    @Test
    void addValidated_closedRoom_isRejected() {
        room.close();
        stubLockedRoom();

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode())
                                .isEqualTo(ErrorCode.ROOM_NOT_ACTIVE));

        verifyNoInteractions(playlistRepository, requestLimiter, eventPublisher);
    }

    @Test
    void addValidated_notJoined_returns403() {
        stubLockedRoom();
        room.changeWatchEnabled(true);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verify(roomMemberRepository).existsByRoomIdAndMemberId(ROOM_ID, MEMBER_ID);
        verifyNoInteractions(playlistRepository, requestLimiter, eventPublisher);
    }

    @Test
    void addValidated_watchDisabled_returns403() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verifyNoInteractions(playlistRepository, requestLimiter, eventPublisher);
    }

    @Test
    void addValidated_duplicateVideo_returns409() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        when(playlistRepository.existsByRoom_IdAndVideoId(ROOM_ID, VIDEO_ID))
                .thenReturn(true);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT));

        verifyNoInteractions(requestLimiter, eventPublisher);
        verify(playlistRepository, never()).saveAndFlush(any());
    }

    @Test
    void addValidated_limiterRejected_returns429WithoutSaving() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        doThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS, "쿨다운 제한"
        )).when(requestLimiter).validateLocked(room, MEMBER_ID, VIDEO, NOW);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        verify(playlistRepository, never()).findMaxSortOrderByRoomId(any());
        verify(playlistRepository, never()).saveAndFlush(any());
        verify(requestLimiter, never()).recordAcceptedLocked(any(), any(), any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void addValidated_emptyQueue_startsAtZeroAndSavesMetadata() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        when(memberRepository.getReferenceById(MEMBER_ID)).thenReturn(member);
        when(member.getId()).thenReturn(MEMBER_ID);
        when(playlistRepository.findMaxSortOrderByRoomId(ROOM_ID))
                .thenReturn((Long) null);
        stubSaveWithId(41L);
        // maxOrder에 대한 Stub을 생략하여 null(비어 있는 대기열)을 반환한다.

        ItemResponse response = service.addValidated(ROOM_ID, MEMBER_ID, VIDEO);

        ArgumentCaptor<StudyRoomPlaylistItem> captor =
                ArgumentCaptor.forClass(StudyRoomPlaylistItem.class);
        verify(playlistRepository).saveAndFlush(captor.capture());
        StudyRoomPlaylistItem saved = captor.getValue();

        assertThat(saved.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(saved.getSortOrder()).isZero();
        assertThat(saved.getQueueStatus()).isEqualTo(StudyRoomQueueStatus.QUEUED);
        assertThat(saved.getDurationMs()).isEqualTo(120_000L);
        assertThat(saved.getVideoTitle()).isEqualTo("검증된 영상");
        assertThat(saved.getChannelTitle()).isEqualTo("테스트 채널");
        assertThat(response.id()).isEqualTo(41L);
        assertThat(response.sortOrder()).isZero();
        assertThat(response.addedBy()).isEqualTo(MEMBER_ID);

        verify(requestLimiter).validateLocked(room, MEMBER_ID, VIDEO, NOW);
        verify(requestLimiter).recordAcceptedLocked(ROOM_ID, MEMBER_ID, NOW);
        verify(eventPublisher).publishEvent(new StudyRoomPlaylistChangedEvent(ROOM_ID));
    }

    @Test
    void addValidated_existingQueue_appendsWithNextSortOrder() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        when(playlistRepository.findMaxSortOrderByRoomId(ROOM_ID)).thenReturn(4L);
        when(memberRepository.getReferenceById(MEMBER_ID)).thenReturn(member);
        when(member.getId()).thenReturn(MEMBER_ID);
        stubSaveWithId(42L);

        ItemResponse response = service.addValidated(ROOM_ID, MEMBER_ID, VIDEO);

        assertThat(response.sortOrder()).isEqualTo(5L);
        var ordered = inOrder(roomRepository, playlistRepository,
                requestLimiter, eventPublisher);
        ordered.verify(roomRepository).findByIdForUpdate(ROOM_ID);
        ordered.verify(playlistRepository).existsByRoom_IdAndVideoId(ROOM_ID, VIDEO_ID);
        ordered.verify(requestLimiter).validateLocked(room, MEMBER_ID, VIDEO, NOW);
        ordered.verify(playlistRepository).findMaxSortOrderByRoomId(ROOM_ID);
        ordered.verify(playlistRepository).saveAndFlush(any(StudyRoomPlaylistItem.class));
        ordered.verify(requestLimiter).recordAcceptedLocked(ROOM_ID, MEMBER_ID, NOW);
        ordered.verify(eventPublisher).publishEvent(new StudyRoomPlaylistChangedEvent(ROOM_ID));
    }

    @Test
    void addValidated_sortOrderOverflow_returns409() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        when(playlistRepository.findMaxSortOrderByRoomId(ROOM_ID))
                .thenReturn(Long.MAX_VALUE);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT));

        verify(playlistRepository, never()).saveAndFlush(any());
        verify(requestLimiter, never()).recordAcceptedLocked(any(), any(), any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void addValidated_recordCooldownFailure_doesNotPublishEvent() {
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        room.changeWatchEnabled(true);
        when(memberRepository.getReferenceById(MEMBER_ID)).thenReturn(member);
        stubSaveWithId(43L);
        doThrow(new IllegalStateException("쿨다운 기록 오류"))
                .when(requestLimiter).recordAcceptedLocked(ROOM_ID, MEMBER_ID, NOW);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("쿨다운 기록 오류");

        verify(playlistRepository).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
        // DB 롤백 자체는 @Transactional + PostgreSQL 통합 테스트 대상.
    }

    // =====================================================
    // 3. 사전 검증 성공 이후 상태 변경(TOCTOU) 재검사
    // =====================================================

    @Test
    void addValidated_rechecksMembershipAfterPreflight() {
        room.changeWatchEnabled(true);
        stubPreflightRoom();
        stubLockedRoom();
        when(roomMemberRepository.existsByRoomIdAndMemberId(ROOM_ID, MEMBER_ID))
                .thenReturn(true, false);

        service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verify(roomMemberRepository, times(2))
                .existsByRoomIdAndMemberId(ROOM_ID, MEMBER_ID);
        verify(playlistRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void addValidated_rechecksDuplicateAfterPreflight() {
        room.changeWatchEnabled(true);
        stubPreflightRoom();
        stubLockedRoom();
        stubJoined(MEMBER_ID);
        when(playlistRepository.existsByRoom_IdAndVideoId(ROOM_ID, VIDEO_ID))
                .thenReturn(false, true);

        service.preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);

        assertThatThrownBy(() -> service.addValidated(ROOM_ID, MEMBER_ID, VIDEO))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode())
                                .isEqualTo(HttpStatus.CONFLICT));

        verify(playlistRepository, times(2))
                .existsByRoom_IdAndVideoId(ROOM_ID, VIDEO_ID);
        verify(playlistRepository, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }
}
