package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.listener.StudyRoomPlaybackChangedEventListener;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.realtime.listener.StudyRoomPlaylistEventListener;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.*;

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
        StudyRoomPlaylistConcurrencyIntegrationTest.TestConfig.class
)
class StudyRoomPlaylistConcurrencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playlist_concurrency_test")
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

    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomPlaylistService playlistService;
    @Autowired StudyRoomPlaybackService playbackService;
    @Autowired StudyRoomPlaylistItemRepository playlistRepository;
    @Autowired TransactionTemplate transactionTemplate;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired StudyRoomPlaylistAddTxService addTxService;

    // STOMP 브로드캐스트 호출을 실제 트랜잭션과 함께 검증
    @MockitoBean SimpMessagingTemplate messagingTemplate;
    @MockitoBean RoomJoinAttemptLimiter joinAttemptLimiter;
    @MockitoBean YoutubeVideoMetadataClient youtubeClient;

    @MockitoBean StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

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

    private static final String VIDEO_A =
            "https://youtu.be/dQw4w9WgXcQ";

    private static final String VIDEO_B =
            "https://youtu.be/jNQXAC9IVRw";

    private static final String VIDEO_C =
            "https://youtu.be/aqz-KE-bpKQ";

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
                        "playlist-owner-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "playlist-owner-" + suffix
                )
        );

        Member guest = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playlist-guest-" + suffix + "@test.local",
                        "회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "playlist-guest-" + suffix
                )
        );

        ownerId = owner.getId();
        registry.connected(ownerSession, ownerId);
        guestId = guest.getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "동시성 검증 방",
                        "재생목록 테스트",
                        5
                )
        ).id();

        roomService.join(roomId, guestId);

        // 모든 테스트는 ON 상태에서 출발
        playlistService.changeWatchSettings(
                roomId,
                ownerId,
                new WatchSettingsRequest(true)
        );

        // fixture 생성 과정에서 발생한 이벤트 기록 제거
        clearInvocations(messagingTemplate);
    }

    /**
     * 두 호출을 동시에 시작시키는 테스트 헬퍼.
     *
     * 각 호출은 Spring Service proxy를 거쳐
     * 서로 다른 트랜잭션에서 실행된다.
     */
    private List<Object> race(
            Callable<?> first,
            Callable<?> second
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Object> a = executor.submit(
                    concurrentAttempt(ready, start, first)
            );

            Future<Object> b = executor.submit(
                    concurrentAttempt(ready, start, second)
            );

            assertThat(
                    ready.await(10, TimeUnit.SECONDS)
            ).isTrue();

            start.countDown();

            return List.of(
                    a.get(20, TimeUnit.SECONDS),
                    b.get(20, TimeUnit.SECONDS)
            );

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Callable<Object> concurrentAttempt(
            CountDownLatch ready,
            CountDownLatch start,
            Callable<?> task
    ) {
        return () -> {

            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError(
                        "작업 시작 대기 시간 초과"
                );
            }

            try {
                return task.call();
            } catch (Exception ex) {
                return ex;
            }
        };
    }

    // =========================================
    // 1. 서로 다른 영상 동시 등록
    // =========================================

    @Test
    void concurrentAdd_assignsDistinctSortOrders()
            throws Exception {

        List<Object> results = race(
                () -> playlistService.add(
                        roomId, ownerId, new AddRequest(VIDEO_A)
                ),
                () -> playlistService.add(
                        roomId, guestId, new AddRequest(VIDEO_B)
                )
        );

        assertThat(results).allSatisfy(result ->
                assertThat(result)
                        .isInstanceOf(ItemResponse.class)
        );

        var items = playlistService
                .getPlaylist(roomId, ownerId)
                .items();

        assertThat(items).hasSize(2);

        assertThat(items)
                .extracting(ItemResponse::sortOrder)
                .containsExactly(0L, 1L);

        assertThat(items)
                .extracting(ItemResponse::videoId)
                .containsExactlyInAnyOrder(
                        "dQw4w9WgXcQ",
                        "jNQXAC9IVRw"
                );
    }

    // =========================================
    // 2. 동일 영상 동시 등록
    // =========================================

    @Test
    void concurrentSameVideo_onlyOneSucceeds()
            throws Exception {

        List<Object> results = race(
                () -> playlistService.add(
                        roomId, ownerId, new AddRequest(VIDEO_A)
                ),
                () -> playlistService.add(
                        roomId, guestId, new AddRequest(VIDEO_A)
                )
        );

        assertThat(
                results.stream()
                        .filter(r -> r instanceof ItemResponse)
                        .count()
        ).isEqualTo(1L);

        assertThat(
                results.stream()
                        .filter(r ->
                                r instanceof ResponseStatusException ex
                                        && ex.getStatusCode().value() == 409
                        )
                        .count()
        ).isEqualTo(1L);

        assertThat(
                playlistRepository
                        .findByRoom_IdOrderBySortOrderAscIdAsc(
                                roomId
                        )
        ).hasSize(1);
    }

    // =========================================
    // 3. OFF 전환과 영상 등록 경쟁
    // =========================================

    @Test
    void concurrentDisableAndAdd_respectsFinalPolicy()
            throws Exception {

        List<Object> results = race(
                () -> playlistService.changeWatchSettings(
                        roomId,
                        ownerId,
                        new WatchSettingsRequest(false)
                ),
                () -> playlistService.add(
                        roomId,
                        guestId,
                        new AddRequest(VIDEO_A)
                )
        );

        assertThat(results.get(0))
                .isInstanceOf(WatchSettingsResponse.class);

        Object addResult = results.get(1);

        // 영상 등록이 먼저 직렬화됐다면 성공 가능.
        // OFF 전환이 먼저였다면 403이어야 함.
        if (!(addResult instanceof ItemResponse)) {

            assertThat(addResult)
                    .isInstanceOfSatisfying(
                            ResponseStatusException.class,
                            ex -> assertThat(
                                    ex.getStatusCode().value()
                            ).isEqualTo(403)
                    );
        }

        PlaylistResponse snapshot =
                playlistService.getPlaylist(roomId, ownerId);

        assertThat(snapshot.watchEnabled()).isFalse();

        assertThat(snapshot.items().size())
                .isEqualTo(
                        addResult instanceof ItemResponse ? 1 : 0
                );
    }

    // =========================================
    // 4. 삭제와 순서 변경 경쟁
    // =========================================

    @Test
    void concurrentDeleteAndReorder_remainsConsistent()
            throws Exception {

        long a = playlistService.add(
                roomId, ownerId, new AddRequest(VIDEO_A)
        ).id();

        long b = playlistService.add(
                roomId, guestId, new AddRequest(VIDEO_B)
        ).id();

        // 테스트 목적은 재생목록 순서 변경이므로
        // 방장의 신청 cooldown을 인위적으로 만료
        jdbcTemplate.update(
                """
                UPDATE study_room_video_request_cooldowns
                SET last_accepted_at =
                    last_accepted_at - INTERVAL '31 seconds'
                WHERE room_id = ?
                  AND member_id = ?
                """,
                roomId,
                ownerId
        );

        long c = playlistService.add(
                roomId, ownerId, new AddRequest(VIDEO_C)
        ).id();

        List<Object> results = race(
                () -> {
                    playlistService.delete(roomId, b, ownerId);
                    return "DELETED";
                },
                () -> playlistService.reorder(
                        roomId,
                        ownerId,
                        new ReorderRequest(
                                List.of(c, b, a)
                        )
                )
        );

        // 삭제는 항상 성공해야 한다.
        assertThat(results.get(0)).isEqualTo("DELETED");

        // 재정렬이 먼저 실행되면 성공,
        // 삭제가 먼저 실행되면 이전 목록 ID 때문에 400.
        Object reorderResult = results.get(1);

        if (!(reorderResult instanceof PlaylistResponse)) {
            assertThat(reorderResult)
                    .isInstanceOfSatisfying(
                            ResponseStatusException.class,
                            ex -> assertThat(
                                    ex.getStatusCode().value()
                            ).isEqualTo(400)
                    );
        }

        var items = playlistService
                .getPlaylist(roomId, ownerId)
                .items();

        assertThat(items)
                .extracting(ItemResponse::id)
                .containsExactlyInAnyOrder(a, c);

        assertThat(
                items.stream()
                        .map(ItemResponse::sortOrder)
                        .distinct()
                        .count()
        ).isEqualTo(2L);
    }

    // =========================================
    // 5. 트랜잭션 롤백 시 DB 및 STOMP 검증
    // =========================================

    @Test
    void rollback_doesNotPersistOrBroadcast() {

        String destination =
                "/topic/rooms/" + roomId + "/playlist";

        transactionTemplate.executeWithoutResult(tx -> {

            addTxService.addValidated(
                    roomId,
                    guestId,
                    new ValidatedYoutubeVideo(
                            "dQw4w9WgXcQ",
                            "롤백 테스트 영상",
                            "테스트 채널",
                            600_000L
                    )
            );

            // 외부 트랜잭션이 아직 커밋되지 않았으므로
            // AFTER_COMMIT STOMP 이벤트가 없어야 한다.
            verify(messagingTemplate, never())
                    .convertAndSend(
                            eq(destination),
                            any(Object.class)
                    );

            tx.setRollbackOnly();
        });

        assertThat(
                playlistService.getPlaylist(roomId, ownerId).items()
        ).isEmpty();

        verify(messagingTemplate, never())
                .convertAndSend(
                        eq(destination),
                        any(Object.class)
                );

        Long cooldownCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM study_room_video_request_cooldowns
                WHERE room_id = ?
                  AND member_id = ?
                """,
                Long.class,
                roomId,
                guestId
        );

        assertThat(cooldownCount).isZero();
    }

    // =========================================
    // 6. 정상 COMMIT 시 재생목록 이벤트
    // =========================================

    @Test
    void commit_publishesPlaylistChanged() {

        playlistService.add(
                roomId,
                guestId,
                new AddRequest(VIDEO_A)
        );

        verify(messagingTemplate).convertAndSend(
                eq("/topic/rooms/" + roomId + "/playlist"),
                eq(
                        new StudyRoomPlaylistEventListener
                                .PlaylistChangedMessage(
                                roomId,
                                "PLAYLIST_CHANGED"
                        )
                )
        );
    }

    // =========================================
    // 7. 설정 변경 COMMIT 이벤트
    // =========================================

    @Test
    void watchSettingsCommit_publishesChangedEvent() {

        playlistService.changeWatchSettings(
                roomId,
                ownerId,
                new WatchSettingsRequest(false)
        );

        verify(messagingTemplate).convertAndSend(
                eq("/topic/rooms/" + roomId + "/watch-settings"),
                eq(
                        new StudyRoomPlaylistEventListener
                                .WatchSettingsChangedMessage(
                                roomId,
                                "WATCH_SETTINGS_CHANGED",
                                false
                        )
                )
        );
    }

    // =========================================
    // 8. 설정 변경 롤백 시 알림 없음
    // =========================================

    @Test
    void watchSettingsRollback_doesNotBroadcast() {

        String destination =
                "/topic/rooms/" + roomId + "/watch-settings";

        transactionTemplate.executeWithoutResult(tx -> {

            playlistService.changeWatchSettings(
                    roomId,
                    ownerId,
                    new WatchSettingsRequest(false)
            );

            tx.setRollbackOnly();
        });

        assertThat(
                playlistService.getPlaylist(roomId, ownerId)
                        .watchEnabled()
        ).isTrue();

        verify(messagingTemplate, never())
                .convertAndSend(
                        eq(destination),
                        any(Object.class)
                );
    }

    @Test
    void concurrentStarts_sameRevisions_commitAndBroadcastOnce() throws Exception {
        var item = playlistService.add(roomId, ownerId, new AddRequest(VIDEO_A));
        var before = autoPlayback.get(roomId, ownerId);
        clearInvocations(messagingTemplate);

        Callable<StudyRoomAutoPlaybackResponse> start = () -> autoPlayback.start(
                roomId, ownerId, before.revision(), before.autoPlaybackRevision());
        var results = race(start, start);
        assertThat(results).filteredOn(StudyRoomAutoPlaybackResponse.class::isInstance).hasSize(1);
        assertThat(results).filteredOn(ResponseStatusException.class::isInstance).singleElement()
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value())
                        .isEqualTo(409));

        var current = autoPlayback.get(roomId, guestId);
        assertThat(current.status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);
        assertThat(current.playbackItemId()).isEqualTo(item.id());
        assertThat(playlistRepository.findById(item.id()).orElseThrow().getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);
        assertThat(current.revision()).isEqualTo(before.revision() + 1);
        assertThat(current.autoPlaybackRevision()).isEqualTo(before.autoPlaybackRevision() + 1);
        String topic = "/topic/rooms/" + roomId + "/playback";
        verify(messagingTemplate).convertAndSend(eq(topic), any(Object.class));
        verify(messagingTemplate).convertAndSend(topic,
                new StudyRoomPlaybackChangedEventListener.PlaybackChangedMessage(
                        roomId, "PLAYBACK_CHANGED", current.revision()));
    }

    @Test
    void manualSeekOnQueuePlayback_returnsConflict() {
        playlistService.add(roomId, ownerId, new AddRequest(VIDEO_A));
        var before = autoPlayback.get(roomId, ownerId);
        var started = autoPlayback.start(roomId, ownerId, before.revision(), before.autoPlaybackRevision());
        clearInvocations(messagingTemplate);
        assertThatThrownBy(() -> playbackService.seek(roomId, ownerId,
                new StudyRoomPlaybackRequests.SeekRequest(30_000L), started.revision()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(409));
        assertThat(playbackService.getPlayback(roomId, guestId).revision()).isEqualTo(started.revision());
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void lateJoiningMember_receivesCurrentPlaybackState() {

        long itemId = playlistService.add(
                roomId,
                ownerId,
                new AddRequest(VIDEO_A)
        ).id();

        roomService.leave(roomId, guestId);
        var before = autoPlayback.get(roomId, ownerId);
        var started = autoPlayback.start(roomId, ownerId, before.revision(), before.autoPlaybackRevision());
        assertThat(started.playbackItemId()).isEqualTo(itemId);
        var ownerSnapshot = playbackService.getPlayback(roomId, ownerId);
        roomService.join(roomId, guestId);

        // 이후 일반 회원이 현재 상태를 조회
        var joinedSnapshot = playbackService.getPlayback(
                roomId,
                guestId
        );

        assertThat(joinedSnapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(joinedSnapshot.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(joinedSnapshot.revision())
                .isEqualTo(started.revision());

        assertThat(joinedSnapshot.anchorAt())
                .isCloseTo(
                        ownerSnapshot.anchorAt(),
                        within(1, ChronoUnit.MICROS)
                );

        assertThat(joinedSnapshot.basePositionMs()).isZero();
        assertThat(joinedSnapshot.currentPositionMs())
                .isEqualTo(java.time.Duration.between(joinedSnapshot.anchorAt(), joinedSnapshot.serverTime()).toMillis());
    }
}