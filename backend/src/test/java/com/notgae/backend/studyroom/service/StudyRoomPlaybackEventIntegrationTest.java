package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;

import com.notgae.backend.realtime.listener.StudyRoomPlaybackChangedEventListener;
import com.notgae.backend.realtime.listener.StudyRoomPlaylistEventListener;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.domain.StudyRoomQueueFinalStatus;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStopReason;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistHistoryRepository;
import org.springframework.web.server.ResponseStatusException;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.youtube.YoutubeVideoMetadataClient;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.dto.StudyRoomAutoPlaybackResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistHistory;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test",
                "spring.security.oauth2.client.registration.google.client-secret=test",
                "spring.security.oauth2.client.registration.naver.client-id=test",
                "spring.security.oauth2.client.registration.naver.client-secret=test"
        }
)
@Import(
        StudyRoomPlaybackEventIntegrationTest.TestConfig.class
)
class StudyRoomPlaybackEventIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playback_event_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    StudyRoomService roomService;

    @Autowired
    StudyRoomPlaylistService playlistService;

    @Autowired
    StudyRoomPlaybackService playbackService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @MockitoBean
    SimpMessagingTemplate messagingTemplate;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    @MockitoBean
    private YoutubeVideoMetadataClient youtubeClient;

    @MockitoBean
    private StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    @Autowired StudyRoomAutoPlaybackControlService autoPlayback;
    @Autowired StudyRoomOwnerConnectionRegistry registry;

    private final String ownerSession = UUID.randomUUID().toString();

    @AfterEach
    void disconnectOwner() {
        registry.disconnected(ownerSession);
    }

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;
    private Long itemId;

    @Autowired StudyRoomPlaylistHistoryRepository history;
    @Autowired StudyRoomPlaylistItemRepository activeItems;
    @Autowired StudyRoomQueuePlaybackService queuePlayback;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        lenient().when(youtubeClient.validate(anyString()))
                .thenAnswer(invocation -> {

                    String videoId = invocation.getArgument(0);

                    return new ValidatedYoutubeVideo(
                            videoId,
                            "테스트 영상",
                            "테스트 채널",
                            600_000L
                    );
                });

        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playback-owner-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "playback-owner-" + suffix
                )
        );

        Member guest = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playback-guest-" + suffix + "@test.local",
                        "회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "playback-guest-" + suffix
                )
        );

        ownerId = owner.getId();
        registry.connected(ownerSession, ownerId);
        guestId = guest.getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "재생 이벤트 통합 테스트",
                        "COMMIT 및 ROLLBACK",
                        5
                )
        ).id();

        roomService.join(roomId, guestId);

        playlistService.changeWatchSettings(
                roomId,
                ownerId,
                new WatchSettingsRequest(true)
        );

        itemId = playlistService.add(
                roomId,
                guestId,
                new AddRequest(
                        "https://youtu.be/dQw4w9WgXcQ"
                )
        ).id();

        clearInvocations(messagingTemplate);
    }

    private String playbackTopic() {
        return "/topic/rooms/" + roomId + "/playback";
    }

    private void assertPlaybackBroadcast(long revision) {

        verify(messagingTemplate, times(1))
                .convertAndSend(
                        eq(playbackTopic()),
                        eq(
                                new StudyRoomPlaybackChangedEventListener
                                        .PlaybackChangedMessage(
                                        roomId,
                                        "PLAYBACK_CHANGED",
                                        revision
                                )
                        )
                );
    }

    private void assertNoPlaybackBroadcast() {

        verify(messagingTemplate, never())
                .convertAndSend(
                        eq(playbackTopic()),
                        any(Object.class)
                );
    }

    private StudyRoomAutoPlaybackResponse startPlayback() {
        var before = autoPlayback.get(roomId, ownerId);
        var started = autoPlayback.start(roomId, ownerId, before.revision(), before.autoPlaybackRevision());
        assertThat(started.status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);
        assertThat(started.playbackItemId()).isEqualTo(itemId);
        assertThat(started.revision()).isEqualTo(before.revision() + 1);
        assertThat(started.autoPlaybackRevision()).isEqualTo(before.autoPlaybackRevision() + 1);
        return started;
    }

    private StudyRoomAutoPlaybackResponse stopPlayback(StudyRoomAutoPlaybackResponse playing) {
        return autoPlayback.stop(roomId, ownerId, playing.revision(), playing.autoPlaybackRevision());
    }

    @Test
    void playbackCommands_broadcastAfterCommit() {
        var playing = transactionTemplate.execute(tx -> {
            var started = startPlayback();
            assertNoPlaybackBroadcast();
            return started;
        });
        assertPlaybackBroadcast(playing.revision());

        var paused = stopPlayback(playing);
        assertThat(paused.status()).isEqualTo(StudyRoomPlaybackStatus.PAUSED);
        assertThat(paused.stopReason()).isEqualTo(StudyRoomPlaybackStopReason.MANUAL);
        assertThat(paused.autoPlaybackEnabled()).isFalse();
        assertPlaybackBroadcast(paused.revision());

        var resumed = startPlayback();
        assertPlaybackBroadcast(resumed.revision());
        var skipped = autoPlayback.skip(roomId, ownerId, resumed.revision(), resumed.autoPlaybackRevision());
        assertThat(skipped.status()).isEqualTo(StudyRoomPlaybackStatus.STOPPED);
        assertPlaybackBroadcast(skipped.revision());
    }

    // =========================================
    // 2. 반복 정지 이벤트 없음
    // =========================================

    @Test
    void stopWhenAlreadyStopped_doesNotBroadcast() {

        var snapshot = playbackService.stop(
                roomId,
                ownerId,
                0L
        );

        assertThat(snapshot.revision()).isZero();

        assertNoPlaybackBroadcast();
    }

    // =========================================
    // 3. 재생 명령 롤백
    // =========================================

    @Test
    void playbackRollback_doesNotPersistOrBroadcast() {

        var before = autoPlayback.get(roomId, ownerId);
        transactionTemplate.executeWithoutResult(tx -> {

            startPlayback();

            // 아직 COMMIT되지 않았으므로 알림 없어야 함
            verifyNoInteractions(messagingTemplate);

            tx.setRollbackOnly();
        });

        var snapshot = playbackService.getPlayback(
                roomId,
                guestId
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(snapshot.revision()).isEqualTo(before.revision());
        var settings = autoPlayback.get(roomId, ownerId);
        assertThat(settings.autoPlaybackEnabled()).isFalse();
        assertThat(settings.playbackItemId()).isNull();
        assertThat(settings.autoPlaybackRevision()).isEqualTo(before.autoPlaybackRevision());
        assertThat(playlistService.getPlaylist(roomId, ownerId).items())
                .extracting(ItemResponse::id).containsExactly(itemId);

        verifyNoInteractions(messagingTemplate);
    }

    // =========================================
    // 4. 현재 재생 영상 삭제
    // =========================================

    @Test
    void deletingCurrentVideo_conflictsAndSkipBroadcastsStop() {

        startPlayback();
        clearInvocations(messagingTemplate);

        assertThatThrownBy(() -> playlistService.delete(roomId, itemId, ownerId))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(409));
        verifyNoInteractions(messagingTemplate);
        var playing = autoPlayback.get(roomId, ownerId);
        autoPlayback.skip(roomId, ownerId, playing.revision(), playing.autoPlaybackRevision());
        assertThat(history.findByOriginalItemId(itemId).orElseThrow().getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);
        assertThat(playlistService.getPlaylist(roomId, ownerId).items()).isEmpty();

        var snapshot = playbackService.getPlayback(
                roomId,
                ownerId
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(snapshot.revision()).isEqualTo(2L);

        assertPlaybackBroadcast(2L);

        verify(messagingTemplate, times(1))
                .convertAndSend(
                        eq("/topic/rooms/" + roomId + "/playlist"),
                        any(
                                StudyRoomPlaylistEventListener
                                        .PlaylistChangedMessage.class
                        )
                );
    }

    // =========================================
    // 5. 같이보기 OFF
    // =========================================

    @Test
    void disablingWatch_broadcastsPlaybackPause() {

        var playing = startPlayback();
        clearInvocations(messagingTemplate);

        playlistService.changeWatchSettings(
                roomId,
                ownerId,
                new WatchSettingsRequest(false)
        );

        var snapshot = playbackService.getPlayback(
                roomId,
                ownerId
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.revision()).isEqualTo(2L);

        assertThat(snapshot.videoId()).isEqualTo(playing.videoId());
        assertThat(snapshot.anchorAt()).isNull();
        assertThat(snapshot.currentPositionMs()).isGreaterThanOrEqualTo(playing.currentPositionMs());
        var settings = autoPlayback.get(roomId, ownerId);
        assertThat(settings.autoPlaybackEnabled()).isFalse();
        assertThat(settings.playbackItemId()).isEqualTo(itemId);
        assertPlaybackBroadcast(2L);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/rooms/" + roomId + "/watch-settings"),
                eq(new StudyRoomPlaylistEventListener.WatchSettingsChangedMessage(
                        roomId, "WATCH_SETTINGS_CHANGED", false))
        );
    }

    // =========================================
    // 6. STOPPED 상태에서 같이보기 OFF
    // =========================================

    @Test
    void disablingAlreadyStoppedWatch_noPlaybackEvent() {

        playlistService.changeWatchSettings(
                roomId,
                ownerId,
                new WatchSettingsRequest(false)
        );

        assertNoPlaybackBroadcast();

        verify(messagingTemplate).convertAndSend(
                eq("/topic/rooms/" + roomId + "/watch-settings"),
                any(Object.class)
        );
    }

    // =========================================
    // 7. OFF 전환 트랜잭션 롤백
    // =========================================

    @Test
    void disableRollback_preservesPlaybackAndNoEvent() {

        var playing = startPlayback();
        clearInvocations(messagingTemplate);

        transactionTemplate.executeWithoutResult(tx -> {

            playlistService.changeWatchSettings(
                    roomId,
                    ownerId,
                    new WatchSettingsRequest(false)
            );

            verifyNoInteractions(messagingTemplate);

            tx.setRollbackOnly();
        });

        var snapshot = playbackService.getPlayback(
                roomId,
                ownerId
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(snapshot.revision()).isEqualTo(playing.revision());
        var settings = autoPlayback.get(roomId, ownerId);
        assertThat(settings.autoPlaybackEnabled()).isTrue();
        assertThat(settings.autoPlaybackRevision()).isEqualTo(playing.autoPlaybackRevision());
        assertThat(settings.playbackItemId()).isEqualTo(itemId);

        assertThat(
                playlistService.getPlaylist(roomId, ownerId)
                        .watchEnabled()
        ).isTrue();

        verifyNoInteractions(messagingTemplate);
    }

    // =========================================
    // 8. 방 폐쇄 시 재생 정지
    // =========================================

    @Test
    void closingRoom_broadcastsPlaybackStop() {

        var playing = startPlayback();
        var queuedA = queueFixture("jNQXAC9IVRw", 1);
        var queuedB = queueFixture("aqz-KE-bpKQ", 2);
        roomService.leave(roomId, guestId);
        clearInvocations(messagingTemplate);

        transactionTemplate.executeWithoutResult(tx -> {
            roomService.close(roomId, ownerId);
            verifyNoInteractions(messagingTemplate);
        });

        var closed = roomRepository.findById(roomId).orElseThrow();
        assertThat(closed.getStatus()).isEqualTo(StudyRoomStatus.CLOSED);
        assertThat(closed.isAutoPlaybackEnabled()).isFalse();
        assertThat(closed.getAutoPlaybackRevision()).isEqualTo(playing.autoPlaybackRevision() + 1);
        assertThat(closed.getPlaybackItem()).isNull();
        assertThat(closed.playbackSnapshot(Instant.now()).status()).isEqualTo(StudyRoomPlaybackStatus.STOPPED);
        assertThat(closed.playbackRevision()).isEqualTo(playing.revision() + 1);
        assertThat(activeItems.countByRoom_Id(roomId)).isZero();

        for (var id : List.of(itemId, queuedA.getId(), queuedB.getId())) {
            var cancelled = history.findByOriginalItemId(id).orElseThrow();
            assertThat(cancelled.getFinalStatus()).isEqualTo(StudyRoomQueueFinalStatus.CANCELLED);
            assertThat(cancelled.getCancellationReason()).isEqualTo("ROOM_CLOSED");
            assertThat(cancelled.getFailureReason()).isNull();
            assertThat(cancelled.getStartedAt() != null).isEqualTo(id.equals(itemId));
        }
        assertPlaybackBroadcast(closed.playbackRevision());
        verify(messagingTemplate).convertAndSend("/topic/rooms/" + roomId + "/playlist",
                new StudyRoomPlaylistEventListener.PlaylistChangedMessage(roomId, "PLAYLIST_CHANGED"));

        clearInvocations(messagingTemplate);
        assertThatThrownBy(() -> roomService.close(roomId, ownerId))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROOM_NOT_ACTIVE));
        assertThat(historyRows()).hasSize(3);
        verifyNoInteractions(messagingTemplate);
    }

    private StudyRoomPlaylistItem queueFixture(String videoId, long sortOrder) {
        var item = StudyRoomPlaylistItem.of(roomRepository.findById(roomId).orElseThrow(),
                memberRepository.findById(ownerId).orElseThrow(), videoId, sortOrder);
        item.setValidatedMetadata(600_000L, "video", "channel");
        return activeItems.saveAndFlush(item);
    }

    private List<java.util.Map<String, Object>> historyRows() {
        return jdbc.queryForList("SELECT * FROM study_room_playlist_history WHERE room_id = ? ORDER BY id", roomId);
    }

    @Test
    void closingEmptyQueue_preservesAllPastHistory() {
        transactionTemplate.executeWithoutResult(tx -> {
            var completed = activeItems.findById(itemId).orElseThrow();
            completed.markPlaying(Instant.now());
            history.save(StudyRoomPlaylistHistory.completed(completed, Instant.now()));
            activeItems.delete(completed);
            activeItems.flush();

            var skipped = queueFixture("jNQXAC9IVRw", 1);
            skipped.markPlaying(Instant.now());
            history.save(StudyRoomPlaylistHistory.skipped(skipped, Instant.now()));
            activeItems.delete(skipped);
            var failed = queueFixture("aqz-KE-bpKQ", 2);
            history.save(StudyRoomPlaylistHistory.failed(failed, Instant.now(), "unavailable"));
            activeItems.delete(failed);
        });
        var before = historyRows();
        assertThat(before).hasSize(3);
        roomService.leave(roomId, guestId);
        clearInvocations(messagingTemplate);
        roomService.close(roomId, ownerId);

        assertThat(roomRepository.findById(roomId).orElseThrow().getStatus()).isEqualTo(StudyRoomStatus.CLOSED);
        assertThat(historyRows()).isEqualTo(before);
        assertNoPlaybackBroadcast();
        verify(messagingTemplate, never()).convertAndSend(eq("/topic/rooms/" + roomId + "/playlist"), any(Object.class));
    }

    @Test
    void closureHistoryInsertFailure_rollsBackEntireClosure() {
        var playing = startPlayback();
        var second = queueFixture("jNQXAC9IVRw", 1);
        // Force the second insert to violate the real unique-original-item constraint.
        history.saveAndFlush(StudyRoomPlaylistHistory.failed(second, Instant.now(), "fixture conflict"));
        roomService.leave(roomId, guestId);
        clearInvocations(messagingTemplate);

        assertThatThrownBy(() -> roomService.close(roomId, ownerId))
                .isInstanceOf(DataIntegrityViolationException.class);
        var current = autoPlayback.get(roomId, ownerId);
        assertThat(current.status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);
        assertThat(current.playbackItemId()).isEqualTo(itemId);
        assertThat(current.autoPlaybackEnabled()).isTrue();
        assertThat(current.revision()).isEqualTo(playing.revision());
        assertThat(current.autoPlaybackRevision()).isEqualTo(playing.autoPlaybackRevision());
        assertThat(activeItems.countByRoom_Id(roomId)).isEqualTo(2);
        assertThat(history.findByOriginalItemId(itemId)).isEmpty();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void pendingQueueStart_cannotPlayAfterCloseCommits() throws Exception {
        // Leave an enabled, idle room with a queued candidate for the scheduler.
        roomService.leave(roomId, guestId);
        var attemptingStart = new CountDownLatch(1);
        var pending = transactionTemplate.execute(tx -> {
            var room = roomRepository.findByIdForUpdate(roomId).orElseThrow();
            room.enableAutoPlayback();
            long expectedRevision = room.playbackRevision();
            var result = CompletableFuture.runAsync(() -> {
                attemptingStart.countDown();
                queuePlayback.startNextIfIdle(roomId, expectedRevision);
            });
            try {
                assertThat(attemptingStart.await(10, TimeUnit.SECONDS)).isTrue();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AssertionError(ex);
            }
            roomService.close(roomId, ownerId);
            return result;
        });
        assertThatThrownBy(() -> pending.get(10, TimeUnit.SECONDS))
                .hasCauseInstanceOf(BusinessException.class)
                .cause().extracting("errorCode").isEqualTo(ErrorCode.ROOM_NOT_ACTIVE);
        assertThat(activeItems.countByRoom_Id(roomId)).isZero();
        assertThat(history.findByOriginalItemId(itemId).orElseThrow().getStartedAt()).isNull();
    }

    @Test
    void reconnectAfterMissingEvents_restoresLatestPlayback() {

        // 1. 방장이 영상 재생
        var started = startPlayback();

        assertThat(started.revision()).isEqualTo(1L);

        // 2. 회원의 소켓 연결이 끊긴 상황을 가정
        // 그 사이 방장이 pause -> resume 수행
        var paused = stopPlayback(started);
        startPlayback();

        // 3. 회원은 이전 이벤트를 놓쳤음
        // 기존 이벤트 호출 기록 제거
        clearInvocations(messagingTemplate);

        // 4. 재연결 후 GET으로 최신 스냅샷 조회
        var restored = playbackService.getPlayback(
                roomId,
                guestId
        );

        // 5. 최신 재생 상태 검증
        assertThat(restored.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(restored.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(restored.revision())
                .isEqualTo(3L);

        assertThat(restored.currentPositionMs())
                .isGreaterThanOrEqualTo(paused.currentPositionMs());

        assertThat(restored.serverTime())
                .isNotNull();

        // 6. GET 조회 자체는 새로운 이벤트를 만들지 않음
        assertNoPlaybackBroadcast();
    }

    @Test
    void pausedPlayback_reconnectReturnsStablePosition() {

        var playing = startPlayback();

        var paused = stopPlayback(playing);

        clearInvocations(messagingTemplate);

        // 재접속한 회원이 두 번 조회
        var first = playbackService.getPlayback(
                roomId,
                guestId
        );

        var second = playbackService.getPlayback(
                roomId,
                guestId
        );

        assertThat(first.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(second.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(first.revision())
                .isEqualTo(paused.revision());

        assertThat(second.revision())
                .isEqualTo(first.revision());

        // PAUSED라면 시간이 지나도 재생 위치가 고정
        assertThat(second.currentPositionMs())
                .isEqualTo(first.currentPositionMs());

        assertNoPlaybackBroadcast();
    }
    @Test
    void brokerFailure_doesNotLoseCommittedPlayback() {

        // 1. 메시지 브로커 전송 실패 시뮬레이션
        doThrow(new IllegalStateException("Broker unavailable"))
                .when(messagingTemplate)
                .convertAndSend(
                        eq(playbackTopic()),
                        any(Object.class)
                );

        // 2. 재생 명령 수행
        var started = startPlayback();

        assertThat(started.revision())
                .isEqualTo(1L);

        assertPlaybackBroadcast(started.revision());

        // 3. STOMP 전송 실패에도 DB COMMIT 결과 유지
        var recovered = playbackService.getPlayback(
                roomId,
                guestId
        );

        assertThat(recovered.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(recovered.revision())
                .isEqualTo(1L);

        assertThat(recovered.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(recovered.currentPositionMs())
                .isGreaterThanOrEqualTo(started.currentPositionMs());
    }
}
