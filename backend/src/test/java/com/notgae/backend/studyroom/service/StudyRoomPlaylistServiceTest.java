package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomWatchSettingsChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.youtube.YoutubeVideoMetadataClient;
import static com.notgae.backend.studyroom.service.StudyRoomPlaylistTestFixture.newRoom;
import static com.notgae.backend.studyroom.service.StudyRoomPlaylistTestFixture.newItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 영상 등록의 호출 순서 및 외부 API 실패 대응은 여기서 검증한다.
 * 가입/중복/같이보기/저장 정책은 StudyRoomPlaylistAddTxServiceTest에서 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class StudyRoomPlaylistServiceTest {

    private static final Long ROOM_ID = 3L;
    private static final UUID OWNER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID MEMBER_ID =
            UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
    private static final String VIDEO_ID = "dQw4w9WgXcQ";
    private static final String VIDEO_URL =
            "https://www.youtube.com/watch?v=" + VIDEO_ID;

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudyRoomPlaylistItemRepository playlistRepository;
    @Mock StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;
    @Mock JdbcTemplate jdbcTemplate;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock StudyRoomPlaylistAddTxService addTxService;
    @Mock YoutubeVideoMetadataClient youtubeClient;
    @Mock Clock clock;

    @InjectMocks StudyRoomPlaylistService service;

    private Member owner;
    private Member member;
    private StudyRoom room;

    @BeforeEach
    void setUp() {
        owner = mock(Member.class);
        member = mock(Member.class);

        // add() 관련 테스트에서는 owner/member ID가 필요하지 않으므로 lenient.
        lenient().when(owner.getId()).thenReturn(OWNER_ID);
        lenient().when(member.getId()).thenReturn(MEMBER_ID);
        lenient().when(clock.instant())
                .thenReturn(
                        Instant.parse("2026-11-05T09:00:00Z")
                );

        room = newRoom(
                ROOM_ID,
                owner,
                "유튜브 공동 재생목록",
                "서비스 테스트"
        );
    }

    /** 설정 변경/삭제/순서 변경 메서드에만 사용하는 DB 접근 Stub. */
    private void stubLockedRoom(UUID requesterId) {
        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));
        when(roomMemberRepository.existsByRoomIdAndMemberId(
                ROOM_ID, requesterId
        )).thenReturn(true);
    }

    @Test
    void add_preflightRejected_doesNotCallYoutubeOrSave() {
        doThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN, "사전 검증 실패"
        )).when(addTxService).preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);

        assertThatThrownBy(() -> service.add(
                ROOM_ID, MEMBER_ID, new AddRequest(VIDEO_URL)
        )).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN)
        );

        verify(addTxService).preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);
        verifyNoInteractions(youtubeClient);
        verify(addTxService, never()).addValidated(any(), any(), any());
    }

    @Test
    void add_validVideo_delegatesInCorrectOrder() {
        ValidatedYoutubeVideo video = new ValidatedYoutubeVideo(
                VIDEO_ID, "테스트 영상", "테스트 채널", 120_000L
        );
        ItemResponse expected = mock(ItemResponse.class);

        when(youtubeClient.validate(VIDEO_ID)).thenReturn(video);
        when(addTxService.addValidated(ROOM_ID, MEMBER_ID, video))
                .thenReturn(expected);

        ItemResponse actual = service.add(
                ROOM_ID, MEMBER_ID, new AddRequest(VIDEO_URL)
        );

        assertThat(actual).isSameAs(expected);
        var ordered = inOrder(addTxService, youtubeClient);
        ordered.verify(addTxService).preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);
        ordered.verify(youtubeClient).validate(VIDEO_ID);
        ordered.verify(addTxService).addValidated(ROOM_ID, MEMBER_ID, video);
    }

    @Test
    void add_youtubeFailure_doesNotCallTransactionalSave() {
        when(youtubeClient.validate(VIDEO_ID))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE, "YouTube API 장애"
                ));

        assertThatThrownBy(() -> service.add(
                ROOM_ID, MEMBER_ID, new AddRequest(VIDEO_URL)
        )).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
        );

        verify(addTxService).preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);
        verify(addTxService, never()).addValidated(any(), any(), any());
    }

    @Test
    void add_metadataMismatch_doesNotSave() {
        when(youtubeClient.validate(VIDEO_ID)).thenReturn(
                new ValidatedYoutubeVideo(
                        "jNQXAC9IVRw", "다른 영상", "테스트 채널", 120_000L
                )
        );

        assertThatThrownBy(() -> service.add(
                ROOM_ID, MEMBER_ID, new AddRequest(VIDEO_URL)
        )).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.BAD_GATEWAY)
        );

        verify(addTxService).preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);
        verify(youtubeClient).validate(VIDEO_ID);
        verify(addTxService, never()).addValidated(any(), any(), any());
    }

    // ==========================================
    // 6. 방장만 같이보기 설정 변경
    // ==========================================

    @Test
    void changeSettings_ownerCanEnable() {

        stubLockedRoom(OWNER_ID);

        WatchSettingsResponse response =
                service.changeWatchSettings(
                        ROOM_ID,
                        OWNER_ID,
                        new WatchSettingsRequest(true)
                );

        assertThat(response.watchEnabled()).isTrue();
        assertThat(room.isWatchEnabled()).isTrue();
    }

    @Test
    void changeSettings_nonOwner_isRejected() {

        stubLockedRoom(MEMBER_ID);

        assertThatThrownBy(
                () -> service.changeWatchSettings(
                        ROOM_ID,
                        MEMBER_ID,
                        new WatchSettingsRequest(true)
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_OWNER_ONLY)
        );
    }

    // ==========================================
    // 7. 미등록자/일반 회원 삭제 거부
    // ==========================================

    @Test
    void delete_otherMembersVideo_isRejected() {

        room.changeWatchEnabled(true);
        stubLockedRoom(MEMBER_ID);

        StudyRoomPlaylistItem item = newItem(
                room,
                owner,
                12L,
                VIDEO_ID,
                0L
        );

        when(playlistRepository.findByIdAndRoom_Id(
                12L,
                ROOM_ID
        )).thenReturn(Optional.of(item));

        assertThatThrownBy(
                () -> service.delete(
                        ROOM_ID,
                        12L,
                        MEMBER_ID
                )
        ).isInstanceOf(ResponseStatusException.class);

        verify(playlistRepository, never()).delete(any());
    }

    // ==========================================
    // 8. 방장 순서 변경
    // ==========================================

    @Test
    void reorder_ownerCanSwapItems() {

        room.changeWatchEnabled(true);
        stubLockedRoom(OWNER_ID);

        StudyRoomPlaylistItem first = newItem(
                room,
                owner,
                10L,
                VIDEO_ID,
                0L
        );

        StudyRoomPlaylistItem second = newItem(
                room,
                member,
                20L,
                "jNQXAC9IVRw",
                1L
        );

        when(playlistRepository
                .findByRoom_IdOrderBySortOrderAscIdAsc(ROOM_ID))
                .thenReturn(List.of(first, second));

        PlaylistResponse response = service.reorder(
                ROOM_ID,
                OWNER_ID,
                new ReorderRequest(List.of(20L, 10L))
        );

        assertThat(response.items())
                .extracting(ItemResponse::id)
                .containsExactly(20L, 10L);

        assertThat(second.getSortOrder()).isZero();
        assertThat(first.getSortOrder()).isEqualTo(1L);

        verify(jdbcTemplate).execute(
                "SET CONSTRAINTS uk_room_playlist_sort_order DEFERRED"
        );

        verify(playlistRepository).flush();

        verify(jdbcTemplate).execute(
                "SET CONSTRAINTS uk_room_playlist_sort_order IMMEDIATE"
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );
    }

    // ==========================================
    // 9. 순서 변경 중복 ID 차단
    // ==========================================

    @Test
    void reorder_duplicateItemIds_isRejected() {

        stubLockedRoom(OWNER_ID);

        StudyRoomPlaylistItem item =
                mock(StudyRoomPlaylistItem.class);

        when(item.getId()).thenReturn(10L);

        when(playlistRepository
                .findByRoom_IdOrderBySortOrderAscIdAsc(ROOM_ID))
                .thenReturn(List.of(item));

        assertThatThrownBy(
                () -> service.reorder(
                        ROOM_ID,
                        OWNER_ID,
                        new ReorderRequest(List.of(10L, 10L))
                )
        ).isInstanceOf(ResponseStatusException.class);

        verify(jdbcTemplate, never()).execute(anyString());
    }

    @Test
    void delete_playingItem_isRejectedWithoutFinishing() {

        stubLockedRoom(OWNER_ID);

        StudyRoomPlaylistItem item = queuedItem(member);

        item.setValidatedMetadata(
                120_000L,
                "테스트 영상",
                "테스트 채널"
        );

        Instant now = Instant.parse("2026-11-05T09:00:00Z");

        item.markPlaying(now);

        room.changePlaybackItem(item);
        room.startPlayback(
                VIDEO_ID,
                0L,
                now
        );

        stubDeleteItem(item);

        long previousRevision = room.playbackRevision();

        assertThatThrownBy(() ->
                service.delete(
                        ROOM_ID,
                        12L,
                        OWNER_ID
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(room.getPlaybackItem())
                .isSameAs(item);

        assertThat(room.playbackRevision())
                .isEqualTo(previousRevision);

        verify(playlistRepository, never()).delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void changeSettings_offWhilePlaying_publishesThreeEvents() {

        Instant now =
                Instant.parse("2026-11-05T09:00:00Z");

        room.changeWatchEnabled(true);
        room.enableAutoPlayback();

        room.startPlayback(
                "abcdefghijk",
                10_000L,
                now.minusSeconds(5)
        );

        long oldRevision = room.playbackRevision();

        stubLockedRoom(OWNER_ID);

        when(clock.instant()).thenReturn(now);

        var response = service.changeWatchSettings(
                ROOM_ID,
                OWNER_ID,
                new WatchSettingsRequest(false)
        );

        assertThat(response.watchEnabled()).isFalse();

        assertThat(room.playbackSnapshot(now).status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(room.playbackSnapshot(now).currentPositionMs())
                .isEqualTo(15_000L);

        assertThat(room.isAutoPlaybackEnabled()).isFalse();

        verify(eventPublisher).publishEvent(
                new StudyRoomWatchSettingsChangedEvent(
                        ROOM_ID,
                        false
                )
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(
                        ROOM_ID
                )
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        ROOM_ID,
                        oldRevision + 1
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void changeSettings_repeatedOff_hasNoExtraEvents() {

        Instant now =
                Instant.parse("2026-11-05T09:00:00Z");

        room.changeWatchEnabled(true);
        stubLockedRoom(OWNER_ID);

        when(clock.instant()).thenReturn(now);

        service.changeWatchSettings(
                ROOM_ID,
                OWNER_ID,
                new WatchSettingsRequest(false)
        );

        service.changeWatchSettings(
                ROOM_ID,
                OWNER_ID,
                new WatchSettingsRequest(false)
        );

        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomWatchSettingsChangedEvent(
                        ROOM_ID,
                        false
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }


    @Test
    void delete_ownQueuedVideo_succeeds() {

        stubLockedRoom(MEMBER_ID);

        StudyRoomPlaylistItem item = queuedItem(member);
        stubDeleteItem(item);

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);

        service.delete(
                ROOM_ID,
                12L,
                MEMBER_ID
        );

        verify(playlistRepository).delete(item);

        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );

        verifyNoMoreInteractions(eventPublisher);

        // 대기열 취소는 재생 revision을 바꾸지 않는다.
        assertThat(room.playbackRevision()).isZero();
    }

    @Test
    void delete_ownerCanDeleteOtherMembersQueuedVideo() {

        stubLockedRoom(OWNER_ID);

        StudyRoomPlaylistItem item = queuedItem(member);
        stubDeleteItem(item);

        service.delete(
                ROOM_ID,
                12L,
                OWNER_ID
        );

        verify(playlistRepository).delete(item);

        verify(eventPublisher, times(1)).publishEvent(
                new StudyRoomPlaylistChangedEvent(ROOM_ID)
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void delete_otherMembersQueuedVideo_isForbidden() {

        stubLockedRoom(MEMBER_ID);

        // 회원이 다른 사람(방장)이 신청한 영상을 삭제 시도
        StudyRoomPlaylistItem item = queuedItem(owner);
        stubDeleteItem(item);

        assertThatThrownBy(() ->
                service.delete(
                        ROOM_ID,
                        12L,
                        MEMBER_ID
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN)
        );

        verify(playlistRepository, never()).delete(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void delete_playingVideo_ownerMustUseSkip() {

        stubLockedRoom(OWNER_ID);

        StudyRoomPlaylistItem item = queuedItem(member);

        item.setValidatedMetadata(
                120_000L,
                "테스트 영상",
                "테스트 채널"
        );

        Instant now =
                Instant.parse("2026-11-05T09:00:00Z");

        item.markPlaying(now);

        room.changeWatchEnabled(true);
        room.changePlaybackItem(item);
        room.startPlayback(
                VIDEO_ID,
                0L,
                now
        );

        stubDeleteItem(item);

        long revision = room.playbackRevision();

        assertThatThrownBy(() ->
                service.delete(
                        ROOM_ID,
                        12L,
                        OWNER_ID
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        // 현재 영상은 그대로 남아 있어야 한다.
        assertThat(room.getPlaybackItem()).isSameAs(item);

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(room.playbackRevision())
                .isEqualTo(revision);

        verify(playlistRepository, never()).delete(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void delete_pausedCurrentVideo_isAlsoForbidden() {

        stubLockedRoom(MEMBER_ID);

        StudyRoomPlaylistItem item = queuedItem(member);

        item.setValidatedMetadata(
                120_000L,
                "일시정지 테스트 영상",
                "테스트 채널"
        );

        Instant startedAt =
                Instant.parse("2026-11-05T09:00:00Z");

        item.markPlaying(startedAt);

        room.changeWatchEnabled(true);
        room.changePlaybackItem(item);

        room.startPlayback(
                VIDEO_ID,
                0L,
                startedAt
        );

        room.pausePlayback(
                startedAt.plusSeconds(5)
        );

        stubDeleteItem(item);

        long revision = room.playbackRevision();

        assertThat(room.playbackSnapshot(
                startedAt.plusSeconds(10)
        ).status()).isEqualTo(
                StudyRoomPlaybackStatus.PAUSED
        );

        assertThatThrownBy(() ->
                service.delete(
                        ROOM_ID,
                        12L,
                        MEMBER_ID
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        assertThat(room.getPlaybackItem()).isSameAs(item);

        assertThat(room.playbackRevision())
                .isEqualTo(revision);

        verify(playlistRepository, never()).delete(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void reorder_nonOwner_isRejectedBeforePlaylistQuery() {
        stubLockedRoom(MEMBER_ID);

        assertThatThrownBy(() ->
                service.reorder(
                        ROOM_ID,
                        MEMBER_ID,
                        new ReorderRequest(List.of())
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_OWNER_ONLY)
        );

        // 방장 권한이 없으면 대기열 조회 및 순서 변경 금지
        verifyNoInteractions(
                playlistRepository,
                jdbcTemplate,
                eventPublisher
        );
    }

    @Test
    void add_metadataAttemptLimitRejectsBeforeYoutubeCall() {
        doThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "요청 횟수 초과"
        )).when(metadataAttemptLimiter).acquire(MEMBER_ID);

        assertThatThrownBy(() -> service.add(
                ROOM_ID,
                MEMBER_ID,
                new AddRequest(VIDEO_URL)
        )).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(429)
        );

        var ordered = inOrder(addTxService, metadataAttemptLimiter);

        ordered.verify(addTxService)
                .preflight(ROOM_ID, MEMBER_ID, VIDEO_ID);
        ordered.verify(metadataAttemptLimiter)
                .acquire(MEMBER_ID);

        verifyNoInteractions(youtubeClient);
        verify(addTxService, never())
                .addValidated(any(), any(), any());
    }

    private StudyRoomPlaylistItem queuedItem(Member requester) {

        // 기존 테스트 조건 유지
        if (!room.isWatchEnabled()) {
            room.changeWatchEnabled(true);
        }

        return newItem(
                room,
                requester,
                12L,
                VIDEO_ID,
                0L
        );
    }

    private void stubDeleteItem(
            StudyRoomPlaylistItem item
    ) {
        when(playlistRepository.findByIdAndRoom_Id(
                12L,
                ROOM_ID
        )).thenReturn(Optional.of(item));
    }
}