package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;

import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.PlayRequest;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.ReorderRequest;
import com.notgae.backend.studyroom.repository.*;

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

import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;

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
@Import(StudyRoomQueueInteropIntegrationTest.TestConfig.class)
class StudyRoomQueueInteropIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("queue_interop_test")
                    .withUsername("test")
                    .withPassword("test");

    // =========================================
    // 테스트 환경
    // =========================================

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }

        @Bean
        @Primary
        AdjustableClock adjustableClock() {
            return new AdjustableClock();
        }
    }

    static class AdjustableClock extends Clock {

        private final ZoneId zone;
        private final AtomicReference<Duration> offset;

        AdjustableClock() {
            this(
                    ZoneOffset.UTC,
                    new AtomicReference<>(Duration.ZERO)
            );
        }

        private AdjustableClock(
                ZoneId zone,
                AtomicReference<Duration> offset
        ) {
            this.zone = zone;
            this.offset = offset;
        }

        void reset() {
            offset.set(Duration.ZERO);
        }

        void advance(Duration duration) {

            if (duration.isNegative()) {
                throw new IllegalArgumentException(
                        "테스트 시간은 뒤로 이동할 수 없습니다."
                );
            }

            offset.updateAndGet(
                    current -> current.plus(duration)
            );
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new AdjustableClock(
                    zone,
                    offset
            );
        }

        @Override
        public Instant instant() {
            return Clock.system(zone)
                    .instant()
                    .plus(offset.get());
        }
    }

    // =========================================
    // Repository
    // =========================================

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    StudyRoomMemberRepository roomMemberRepository;

    @Autowired
    StudyRoomPlaylistItemRepository playlistRepository;

    @Autowired
    StudyRoomPlaylistHistoryRepository historyRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    // =========================================
    // Service
    // =========================================

    @Autowired
    StudyRoomQueuePlaybackService queuePlaybackService;

    @Autowired
    StudyRoomPlaylistFinishService finishService;

    @Autowired
    StudyRoomPlaylistService playlistService;

    @Autowired
    StudyRoomPlaybackService playbackService;

    @Autowired
    StudyRoomPlaybackCompletionScanService scanService;

    @Autowired
    AdjustableClock clock;

    @Autowired
    StudyRoomOwnerConnectionRegistry ownerConnectionRegistry;

    @Autowired
    StudyRoomOnlineQueuePlaybackService onlineQueueService;

    @Autowired
    StudyRoomIdleAutoPlaybackScanService idleScanService;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    @MockitoBean
    SimpMessagingTemplate messagingTemplate;

    private Long roomId;
    private UUID ownerId;
    private UUID guestId;

    // =========================================
    // Fixture
    // =========================================

    @BeforeEach
    void setUp() {

        clock.reset();

        transactionTemplate.executeWithoutResult(tx -> {

            String suffix = UUID.randomUUID().toString();

            Member owner = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "queue-owner-" + suffix + "@test.local",
                            "방장",
                            null,
                            OAuthProvider.GOOGLE,
                            "queue-owner-" + suffix
                    )
            );

            Member guest = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "queue-guest-" + suffix + "@test.local",
                            "회원",
                            null,
                            OAuthProvider.GOOGLE,
                            "queue-guest-" + suffix
                    )
            );

            StudyRoom room = StudyRoom.builder()
                    .owner(owner)
                    .name("FIFO 자동재생 통합 테스트")
                    .description("종료 및 이력 검증")
                    .capacity(5)
                    .build();

            room.changeWatchEnabled(true);
            room.enableAutoPlayback();

            roomRepository.saveAndFlush(room);

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(room)
                            .member(owner)
                            .build()
            );

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(room)
                            .member(guest)
                            .build()
            );

            roomId = room.getId();
            ownerId = owner.getId();
            guestId = guest.getId();
        });
    }

    private Long addItem(
            String videoId,
            long sortOrder,
            UUID requesterId
    ) {

        return transactionTemplate.execute(tx -> {

            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            Member requester = memberRepository
                    .getReferenceById(requesterId);

            StudyRoomPlaylistItem item =
                    StudyRoomPlaylistItem.of(
                            room,
                            requester,
                            videoId,
                            sortOrder
                    );

            item.setValidatedMetadata(
                    120_000L,
                    "테스트 영상 " + videoId,
                    "테스트 채널"
            );

            return playlistRepository
                    .saveAndFlush(item)
                    .getId();
        });
    }

    // =========================================
    // 1. A 완료 -> 이력 -> B 시작
    // =========================================

    @Test
    void completedVideo_archived_thenNextVideoStarts() {

        Long a = addItem(
                "aaaaaaaaaaa", 0L, guestId
        );

        Long b = addItem(
                "bbbbbbbbbbb", 1L, ownerId
        );

        // A 자동 시작
        var started = queuePlaybackService.startNextIfIdle(
                roomId,
                0L
        ).orElseThrow();

        assertThat(started.itemId()).isEqualTo(a);
        assertThat(started.revision()).isEqualTo(1L);

        // 아직 영상 길이에 도달하지 않음
        assertThat(
                finishService.completeIfElapsed(
                        roomId,
                        started.revision()
                )
        ).isEmpty();

        // 테스트 서버 시간을 121초 진행
        clock.advance(Duration.ofSeconds(121));

        // A 완료
        var completed = finishService.completeIfElapsed(
                roomId,
                started.revision()
        ).orElseThrow();

        assertThat(completed.itemId()).isEqualTo(a);

        assertThat(completed.finalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        assertThat(completed.revision()).isEqualTo(2L);

        assertThat(playlistRepository.findById(a)).isEmpty();

        // A의 이력은 보존
        var history = historyRepository
                .findByOriginalItemId(a)
                .orElseThrow();

        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        // B는 아직 QUEUED
        var waiting = playlistRepository
                .findById(b)
                .orElseThrow();

        assertThat(waiting.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);

        // 종료 후 다음 영상 선택
        var next = queuePlaybackService.startNextIfIdle(
                roomId,
                completed.revision()
        ).orElseThrow();

        assertThat(next.itemId()).isEqualTo(b);
        assertThat(next.revision()).isEqualTo(3L);

        assertThat(playlistRepository
                .findById(b)
                .orElseThrow()
                .getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(1L);
    }

    // =========================================
    // 2. 재생 중 영상 DELETE -> SKIPPED
    // =========================================


    @Test
    void deletingCurrentVideo_isRejected_thenSkipArchivesAsSkipped() {

        // 1. 회원이 영상 신청
        Long a = addItem(
                "ccccccccccc",
                0L,
                guestId
        );

        // 2. FIFO 대기열에서 영상 자동 재생 시작
        queuePlaybackService.startNextIfIdle(
                roomId,
                0L
        ).orElseThrow();

        var playingRoom = roomRepository
                .findById(roomId)
                .orElseThrow();

        assertThat(playingRoom.getPlaybackItem())
                .isNotNull();

        assertThat(playingRoom.getPlaybackItem().getId())
                .isEqualTo(a);

        assertThat(
                playingRoom.playbackSnapshot(
                        clock.instant()
                ).status()
        ).isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(playingRoom.playbackRevision())
                .isEqualTo(1L);

        // 3. 방장이라도 재생 중인 영상은 DELETE 불가
        assertThatThrownBy(() ->
                playlistService.delete(
                        roomId,
                        a,
                        ownerId
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        // 4. DELETE 실패 후에도 재생 영상과 대기열 유지
        assertThat(playlistRepository.findById(a))
                .isPresent();

        assertThat(
                playlistRepository.findById(a)
                        .orElseThrow()
                        .getQueueStatus()
        ).isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(
                historyRepository.findByOriginalItemId(a)
        ).isEmpty();

        var beforeSkip = roomRepository
                .findById(roomId)
                .orElseThrow();

        assertThat(beforeSkip.getPlaybackItem())
                .isNotNull();

        assertThat(beforeSkip.getPlaybackItem().getId())
                .isEqualTo(a);

        assertThat(beforeSkip.playbackRevision())
                .isEqualTo(1L);

        // 5. 방장이 SKIP 명령으로 현재 영상 종료
        long expectedRevision = beforeSkip.playbackRevision();

        finishService.skipCurrent(
                roomId,
                ownerId,
                expectedRevision
        );

        // 6. 활성 대기열에서 제거 확인
        assertThat(playlistRepository.findById(a))
                .isEmpty();

        // 7. SKIPPED 이력 저장 확인
        var history = historyRepository
                .findByOriginalItemId(a)
                .orElseThrow();

        assertThat(history.getOriginalItemId())
                .isEqualTo(a);

        assertThat(history.getVideoId())
                .isEqualTo("ccccccccccc");

        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);

        // 8. 현재 재생 상태 초기화 확인
        var room = roomRepository
                .findById(roomId)
                .orElseThrow();

        assertThat(room.getPlaybackItem())
                .isNull();

        assertThat(
                room.playbackSnapshot(
                        clock.instant()
                ).status()
        ).isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(
                room.playbackSnapshot(
                        clock.instant()
                ).videoId()
        ).isNull();

        // 최초 재생 1회 + 건너뛰기 1회
        assertThat(room.playbackRevision())
                .isEqualTo(2L);
    }


    // =========================================
    // 3. 회원이 본인 재생 영상을 삭제하면 403
    // =========================================

    @Test
    void memberCannotDeleteCurrentlyPlayingVideo() {

        Long a = addItem(
                "ddddddddddd", 0L, guestId
        );

        queuePlaybackService.startNextIfIdle(
                roomId, 0L
        ).orElseThrow();

        assertThatThrownBy(() ->
                playlistService.delete(
                        roomId,
                        a,
                        guestId
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        assertThat(playlistRepository.findById(a))
                .isPresent();

        assertThat(historyRepository
                .findByOriginalItemId(a))
                .isEmpty();
    }

    // =========================================
    // 4. 대기 영상 삭제는 현재 재생에 영향 없음
    // =========================================

    @Test
    void deletingQueuedVideo_keepsCurrentPlayback() {

        Long a = addItem(
                "eeeeeeeeeee", 0L, ownerId
        );

        Long b = addItem(
                "fffffffffff", 1L, guestId
        );

        var started = queuePlaybackService.startNextIfIdle(
                roomId,
                0L
        ).orElseThrow();

        playlistService.delete(
                roomId,
                b,
                guestId
        );

        assertThat(playlistRepository.findById(b))
                .isEmpty();

        assertThat(historyRepository
                .findByOriginalItemId(b))
                .isEmpty();

        assertThat(playlistRepository
                .findById(a)
                .orElseThrow()
                .getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        var room = roomRepository
                .findById(roomId)
                .orElseThrow();

        assertThat(room.playbackRevision())
                .isEqualTo(started.revision());

        assertThat(room.playbackSnapshot(clock.instant()).status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);
    }

    // =========================================
    // 5. 자동 모드에서는 수동 play 금지
    // =========================================

    @Test
    void manualPlay_whenAutoEnabled_returns409() {

        Long a = addItem(
                "ggggggggggg", 0L, ownerId
        );

        assertThatThrownBy(() ->
                playbackService.play(
                        roomId,
                        ownerId,
                        new PlayRequest(a, 0L),
                        0L
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        assertThat(playlistRepository
                .findById(a)
                .orElseThrow()
                .getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);

        assertThat(roomRepository
                .findById(roomId)
                .orElseThrow()
                .playbackRevision())
                .isZero();
    }

    // =========================================
    // 6. 재생 중인 영상 위치 고정
    // =========================================

    @Test
    void reorder_keepsPlayingItemFixed() {

        Long a = addItem(
                "hhhhhhhhhhh", 0L, ownerId
        );

        Long b = addItem(
                "iiiiiiiiiii", 1L, guestId
        );

        Long c = addItem(
                "jjjjjjjjjjj", 2L, ownerId
        );

        queuePlaybackService.startNextIfIdle(
                roomId,
                0L
        ).orElseThrow();

        // PLAYING A를 두 번째 위치로 옮기려는 요청
        assertThatThrownBy(() ->
                playlistService.reorder(
                        roomId,
                        ownerId,
                        new ReorderRequest(
                                List.of(b, a, c)
                        )
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        // A 위치 유지, B/C만 순서 변경
        var result = playlistService.reorder(
                roomId,
                ownerId,
                new ReorderRequest(
                        List.of(a, c, b)
                )
        );

        assertThat(result.items())
                .extracting(item -> item.id())
                .containsExactly(a, c, b);

        assertThat(playlistRepository
                .findByRoom_IdOrderBySortOrderAscIdAsc(roomId))
                .extracting(StudyRoomPlaylistItem::getId)
                .containsExactly(a, c, b);
    }

    @Test
    void schedulerScan_findsElapsedVideo_andArchivesIt() {

        Long a = addItem(
                "aaaaaaaaaaa",
                0L,
                guestId
        );

        Long b = addItem(
                "bbbbbbbbbbb",
                1L,
                ownerId
        );

        // 1. 영상 A 시작
        var started = queuePlaybackService.startNextIfIdle(
                roomId,
                0L
        ).orElseThrow();

        assertThat(started.itemId()).isEqualTo(a);

        // 현재 테스트 방만 스캔
        // 이전 테스트에서 생성한 방은 제외한다.
        long afterId = roomId - 1L;

        // 2. 영상 길이에 도달하기 전
        var before = scanService.scanAfter(
                afterId,
                100
        );

        assertThat(before.duePlaybacks())
                .isEmpty();

        // 3. 서버 시간 121초 진행
        clock.advance(Duration.ofSeconds(121));

        // 4. 완료 후보 조회
        var batch = scanService.scanAfter(
                afterId,
                100
        );

        assertThat(batch.duePlaybacks())
                .containsExactly(
                        new StudyRoomPlaybackCompletionScanService
                                .DuePlayback(
                                roomId,
                                a,
                                started.revision()
                        )
                );

        // 5. 완료 처리
        var completed = finishService.completeIfElapsed(
                roomId,
                batch.duePlaybacks()
                        .getFirst()
                        .expectedRevision()
        ).orElseThrow();

        assertThat(completed.itemId())
                .isEqualTo(a);

        assertThat(completed.finalStatus())
                .isEqualTo(
                        StudyRoomQueueFinalStatus.COMPLETED
                );

        // 6. 활성 목록에서 원본 제거
        assertThat(playlistRepository.findById(a))
                .isEmpty();

        // 7. 완료 이력 보존
        var history = historyRepository
                .findByOriginalItemId(a)
                .orElseThrow();

        assertThat(history.getFinalStatus())
                .isEqualTo(
                        StudyRoomQueueFinalStatus.COMPLETED
                );

        // 8. 영상 B는 아직 QUEUED
        var nextItem = playlistRepository
                .findById(b)
                .orElseThrow();

        assertThat(nextItem.getQueueStatus())
                .isEqualTo(
                        StudyRoomQueueStatus.QUEUED
                );

        // 9. 재생 상태 확인
        var room = roomRepository
                .findById(roomId)
                .orElseThrow();

        assertThat(
                room.playbackSnapshot(
                        clock.instant()
                ).status()
        ).isEqualTo(
                StudyRoomPlaybackStatus.STOPPED
        );

        assertThat(room.getPlaybackItem())
                .isNull();

        // 10. 완료한 영상이 재검색되지 않음
        var after = scanService.scanAfter(
                afterId,
                100
        );

        assertThat(after.duePlaybacks())
                .isEmpty();
    }

    @Test
    void completedWhileOwnerOffline_keepsNextVideoQueued() {

        Long a = addItem("aaaaaaaaaaa", 0L, ownerId);
        Long b = addItem("bbbbbbbbbbb", 1L, guestId);

        String sessionId = "owner-" + UUID.randomUUID();

        ownerConnectionRegistry.connected(sessionId, ownerId);

        long startedRevision;

        try {
            var started = onlineQueueService
                    .startNextIfOwnerOnline(roomId, 0L)
                    .orElseThrow();

            assertThat(started.itemId()).isEqualTo(a);

            startedRevision = started.revision();

        } finally {
            ownerConnectionRegistry.disconnected(sessionId);
        }

        // 방장 오프라인인 상태에서 A의 재생 시간이 종료됨
        clock.advance(Duration.ofSeconds(121));

        var completed = finishService.completeIfElapsed(
                roomId,
                startedRevision
        ).orElseThrow();

        assertThat(completed.finalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        // DB에는 다음 영상 B가 대기 중
        var idle = idleScanService.scanAfter(
                roomId - 1L,
                100
        );

        assertThat(idle.candidates())
                .contains(
                        new StudyRoomIdleAutoPlaybackScanService
                                .IdleCandidate(
                                roomId,
                                completed.revision()
                        )
                );

        // 그러나 방장이 없으므로 B는 시작할 수 없음
        var next = onlineQueueService.startNextIfOwnerOnline(
                roomId,
                completed.revision()
        );

        assertThat(next).isEmpty();

        assertThat(
                playlistRepository.findById(b)
                        .orElseThrow()
                        .getQueueStatus()
        ).isEqualTo(StudyRoomQueueStatus.QUEUED);

        assertThat(
                roomRepository.findById(roomId)
                        .orElseThrow()
                        .playbackSnapshot(clock.instant())
                        .status()
        ).isEqualTo(StudyRoomPlaybackStatus.STOPPED);
    }

    @Test
    void completedVideo_startsNextWhenOwnerOnline() {

        Long a = addItem("ccccccccccc", 0L, ownerId);
        Long b = addItem("ddddddddddd", 1L, guestId);

        String sessionId = "owner-" + UUID.randomUUID();

        ownerConnectionRegistry.connected(sessionId, ownerId);

        try {
            // A 시작
            var first = onlineQueueService
                    .startNextIfOwnerOnline(roomId, 0L)
                    .orElseThrow();

            assertThat(first.itemId()).isEqualTo(a);
            assertThat(first.revision()).isEqualTo(1L);

            // A 종료
            clock.advance(Duration.ofSeconds(121));

            var completed = finishService.completeIfElapsed(
                    roomId,
                    first.revision()
            ).orElseThrow();

            assertThat(completed.revision()).isEqualTo(2L);

            // 스케줄러의 유휴방 조회와 동일한 경로
            var idle = idleScanService.scanAfter(
                    roomId - 1L,
                    100
            );

            assertThat(idle.candidates())
                    .contains(
                            new StudyRoomIdleAutoPlaybackScanService
                                    .IdleCandidate(roomId, 2L)
                    );

            // B 자동 시작
            var second = onlineQueueService
                    .startNextIfOwnerOnline(
                            roomId,
                            completed.revision()
                    )
                    .orElseThrow();

            assertThat(second.itemId()).isEqualTo(b);
            assertThat(second.revision()).isEqualTo(3L);

            assertThat(
                    playlistRepository.findById(a)
            ).isEmpty();

            assertThat(
                    historyRepository.findByOriginalItemId(a)
                            .orElseThrow()
                            .getFinalStatus()
            ).isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

            assertThat(
                    playlistRepository.findById(b)
                            .orElseThrow()
                            .getQueueStatus()
            ).isEqualTo(StudyRoomQueueStatus.PLAYING);

            // 동일 revision으로 다시 시작하면 중복 실행되지 않음
            assertThat(
                    onlineQueueService.startNextIfOwnerOnline(
                            roomId,
                            completed.revision()
                    )
            ).isEmpty();

        } finally {
            ownerConnectionRegistry.disconnected(sessionId);
        }
    }
}