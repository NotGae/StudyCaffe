package com.notgae.backend.studyroom.repository;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.*;

import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos;
import com.notgae.backend.studyroom.service.StudyRoomPlaylistService;
import com.notgae.backend.studyroom.service.StudyRoomVideoMetadataAttemptLimiter;
import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.youtube.YoutubeVideoMetadataClient;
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

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
        }
)
@Import(StudyRoomPlaylistPersistenceIntegrationTest.TestCacheConfig.class)
class StudyRoomPlaylistPersistenceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playlist_queue_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private StudyRoomRepository roomRepository;

    @Autowired
    private StudyRoomMemberRepository roomMemberRepository;

    @Autowired
    private StudyRoomPlaylistItemRepository playlistRepository;

    @Autowired
    private StudyRoomPlaylistHistoryRepository historyRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StudyRoomPlaylistService playlistService;

    @MockitoBean
    private YoutubeVideoMetadataClient youtubeClient;

    @MockitoBean
    private StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    private Long roomId;
    private UUID ownerId;
    private UUID memberId;

    @BeforeEach
    void setUp() {

        transactionTemplate.executeWithoutResult(status -> {

            String suffix = UUID.randomUUID().toString();

            Member owner = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "queue-owner-" + suffix + "@test.local",
                            "테스트 방장",
                            null,
                            OAuthProvider.GOOGLE,
                            "queue-owner-" + suffix
                    )
            );

            Member member = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "queue-member-" + suffix + "@test.local",
                            "테스트 회원",
                            null,
                            OAuthProvider.GOOGLE,
                            "queue-member-" + suffix
                    )
            );

            StudyRoom room = roomRepository.saveAndFlush(
                    StudyRoom.builder()
                            .owner(owner)
                            .name("자동 대기열 통합 테스트")
                            .description("PostgreSQL FIFO 테스트")
                            .capacity(3)
                            .build()
            );

            room.changeWatchEnabled(true);

            room = roomRepository.saveAndFlush(room);

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(room)
                            .member(owner)
                            .build()
            );

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(room)
                            .member(member)
                            .build()
            );

            roomId = room.getId();
            ownerId = owner.getId();
            memberId = member.getId();
        });
    }

    // =========================================
    // 테스트 데이터 생성 헬퍼
    // =========================================

    private Long addQueued(
            String videoId,
            long sortOrder,
            UUID requesterId
    ) {
        return transactionTemplate.execute(status -> {

            StudyRoom room =
                    roomRepository.getReferenceById(roomId);

            Member requester =
                    memberRepository.getReferenceById(requesterId);

            StudyRoomPlaylistItem item =
                    StudyRoomPlaylistItem.of(
                            room,
                            requester,
                            videoId,
                            sortOrder
                    );

            return playlistRepository
                    .saveAndFlush(item)
                    .getId();
        });
    }

    private void markPlaying(Long itemId) {

        transactionTemplate.executeWithoutResult(status -> {

            StudyRoomPlaylistItem item =
                    playlistRepository.findById(itemId)
                            .orElseThrow();

            item.setValidatedMetadata(
                    120_000L,
                    "테스트 영상",
                    "테스트 채널"
            );

            item.markPlaying(Instant.now());

            playlistRepository.flush();
        });
    }

    // =========================================
    // 1. FIFO 및 활성 개수 조회
    // =========================================

    @Test
    void queuedItems_followFifoOrder_andCountsAreCorrect() {

        Long a = addQueued(
                "aaaaaaaaaaa", 0L, ownerId
        );

        Long b = addQueued(
                "bbbbbbbbbbb", 1L, memberId
        );

        Long c = addQueued(
                "ccccccccccc", 2L, ownerId
        );

        var first = playlistRepository
                .findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                        roomId,
                        StudyRoomQueueStatus.QUEUED
                );

        assertThat(first).isPresent();
        assertThat(first.orElseThrow().getId()).isEqualTo(a);

        List<Long> ids = playlistRepository
                .findByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                        roomId,
                        StudyRoomQueueStatus.QUEUED
                )
                .stream()
                .map(StudyRoomPlaylistItem::getId)
                .toList();

        assertThat(ids).containsExactly(a, b, c);

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(3L);

        assertThat(
                playlistRepository.countByRoom_IdAndAddedBy_Id(
                        roomId, ownerId
                )
        ).isEqualTo(2L);

        assertThat(
                playlistRepository.countByRoom_IdAndAddedBy_Id(
                        roomId, memberId
                )
        ).isEqualTo(1L);

        // B를 재생 대상으로 변경하더라도
        // 활성 목록에는 남아 있으며 QUEUED 조회에서는 제외
        markPlaying(b);

        List<Long> queuedIds = playlistRepository
                .findByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                        roomId,
                        StudyRoomQueueStatus.QUEUED
                )
                .stream()
                .map(StudyRoomPlaylistItem::getId)
                .toList();

        assertThat(queuedIds).containsExactly(a, c);

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(3L);
    }

    // =========================================
    // 2. 완료 이력 저장 및 원본 제거
    // =========================================

    @Test
    void completedItem_movesToHistory_andOriginalIsDeleted() {

        Long itemId = addQueued(
                "ddddddddddd", 0L, memberId
        );

        // 먼저 현재 재생 대상으로 연결한다.
        transactionTemplate.executeWithoutResult(status -> {

            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            StudyRoomPlaylistItem item =
                    playlistRepository.findById(itemId)
                            .orElseThrow();

            item.setValidatedMetadata(
                    120_000L,
                    "완료될 영상",
                    "테스트 채널"
            );

            item.markPlaying(Instant.now());

            room.changePlaybackItem(item);

            roomRepository.flush();
        });

        // 하나의 트랜잭션으로 종료 이력을 만들고 원본 삭제
        transactionTemplate.executeWithoutResult(status -> {

            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            StudyRoomPlaylistItem item =
                    playlistRepository.findById(itemId)
                            .orElseThrow();

            StudyRoomPlaylistHistory history =
                    StudyRoomPlaylistHistory.completed(
                            item,
                            Instant.now().plusSeconds(1)
                    );

            historyRepository.saveAndFlush(history);

            // FK 참조 해제
            room.changePlaybackItem(null);
            roomRepository.flush();

            // 참조가 해제된 다음 원본 삭제
            playlistRepository.delete(item);
            playlistRepository.flush();
        });

        // 별도 조회로 DB 최종 상태 확인
        assertThat(playlistRepository.findById(itemId))
                .isEmpty();

        StudyRoomPlaylistHistory history =
                historyRepository.findByOriginalItemId(itemId)
                        .orElseThrow();

        assertThat(history.getOriginalItemId())
                .isEqualTo(itemId);

        assertThat(history.getVideoId())
                .isEqualTo("ddddddddddd");

        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isZero();

        Long currentPlaybackItemId = jdbcTemplate.query(
                """
                SELECT playback_item_id
                FROM study_rooms
                WHERE id = ?
                """,
                rs -> rs.next()
                        ? rs.getObject(1, Long.class)
                        : null,
                roomId
        );

        assertThat(currentPlaybackItemId).isNull();
    }

    // =========================================
    // 3. 완료 영상 재신청 허용
    // =========================================

    @Test
    void completedVideo_canBeRequestedAgain() {

        Long originalId = addQueued(
                "eeeeeeeeeee", 0L, ownerId
        );

        markPlaying(originalId);

        transactionTemplate.executeWithoutResult(status -> {

            StudyRoomPlaylistItem item =
                    playlistRepository.findById(originalId)
                            .orElseThrow();

            historyRepository.saveAndFlush(
                    StudyRoomPlaylistHistory.completed(
                            item,
                            Instant.now().plusSeconds(1)
                    )
            );

            playlistRepository.delete(item);
            playlistRepository.flush();
        });

        // 동일 videoId로 새 신청 생성
        Long newItemId = addQueued(
                "eeeeeeeeeee", 0L, ownerId
        );

        assertThat(newItemId).isNotEqualTo(originalId);

        assertThat(
                historyRepository.findByOriginalItemId(originalId)
        ).isPresent();

        assertThat(playlistRepository.findById(newItemId))
                .isPresent();

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(1L);
    }

    // =========================================
    // 4. 방마다 PLAYING은 최대 하나
    // =========================================

    @Test
    void onlyOnePlayingItemPerRoom_isEnforcedByDatabase() {

        Long firstId = addQueued(
                "fffffffffff", 0L, ownerId
        );

        Long secondId = addQueued(
                "ggggggggggg", 1L, memberId
        );

        markPlaying(firstId);

        // 두 번째 PLAYING은 PostgreSQL 부분 UNIQUE 인덱스 위반
        assertThatThrownBy(() ->
                markPlaying(secondId)
        ).isInstanceOf(DataIntegrityViolationException.class);

        // 실패 트랜잭션은 롤백되어야 함
        StudyRoomPlaylistItem first =
                playlistRepository.findById(firstId)
                        .orElseThrow();

        StudyRoomPlaylistItem second =
                playlistRepository.findById(secondId)
                        .orElseThrow();

        assertThat(first.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.PLAYING);

        assertThat(second.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);
    }

    // =========================================
    // 5. 원본 항목의 중복 이력 저장 차단
    // =========================================

    @Test
    void duplicateHistory_isRejectedByDatabase() {

        Long itemId = addQueued(
                "hhhhhhhhhhh", 0L, ownerId
        );

        markPlaying(itemId);

        transactionTemplate.executeWithoutResult(status -> {

            StudyRoomPlaylistItem item =
                    playlistRepository.findById(itemId)
                            .orElseThrow();

            historyRepository.saveAndFlush(
                    StudyRoomPlaylistHistory.completed(
                            item,
                            Instant.now().plusSeconds(1)
                    )
            );
        });

        assertThatThrownBy(() ->
                transactionTemplate.executeWithoutResult(status -> {

                    StudyRoomPlaylistItem item =
                            playlistRepository.findById(itemId)
                                    .orElseThrow();

                    historyRepository.saveAndFlush(
                            StudyRoomPlaylistHistory.skipped(
                                    item,
                                    Instant.now().plusSeconds(2)
                            )
                    );
                })
        ).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(
                historyRepository.existsByOriginalItemId(itemId)
        ).isTrue();

        assertThat(
                historyRepository.findByRoom_IdOrderByFinishedAtDescIdDesc(
                        roomId,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        ).isEqualTo(1L);
    }

    @Test
    void add_validVideo_savesQueueItemAndCooldown() {

        String videoId = "aaaaaaaaaaa";

        when(youtubeClient.validate(videoId))
                .thenAnswer(invocation -> {

                    // YouTube API 호출은 트랜잭션 밖이어야 한다.
                    assertThat(
                            TransactionSynchronizationManager
                                    .isActualTransactionActive()
                    ).isFalse();

                    return new ValidatedYoutubeVideo(
                            videoId,
                            "검증된 테스트 영상",
                            "테스트 채널",
                            120_000L
                    );
                });

        var response = playlistService.add(
                roomId,
                memberId,
                new StudyRoomPlaylistDtos.AddRequest(
                        "https://www.youtube.com/watch?v=" + videoId
                )
        );

        var item = playlistRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(item.getVideoId()).isEqualTo(videoId);

        assertThat(item.getQueueStatus())
                .isEqualTo(StudyRoomQueueStatus.QUEUED);

        assertThat(item.getDurationMs()).isEqualTo(120_000L);

        assertThat(item.getVideoTitle())
                .isEqualTo("검증된 테스트 영상");

        assertThat(item.getChannelTitle())
                .isEqualTo("테스트 채널");

        Long cooldownCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM study_room_video_request_cooldowns
                WHERE room_id = ?
                  AND member_id = ?
                """,
                Long.class,
                roomId,
                memberId
        );

        assertThat(cooldownCount).isEqualTo(1L);

        verify(youtubeClient, times(1)).validate(videoId);
    }

    @Test
    void add_youtubeApiFailure_doesNotSaveAnything() {

        String videoId = "bbbbbbbbbbb";

        when(youtubeClient.validate(videoId))
                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "YouTube API 장애"
                        )
                );

        assertThatThrownBy(() ->
                playlistService.add(
                        roomId,
                        memberId,
                        new StudyRoomPlaylistDtos.AddRequest(
                                "https://www.youtube.com/watch?v=" + videoId
                        )
                )
        )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException error =
                            (ResponseStatusException) ex;

                    assertThat(error.getStatusCode())
                            .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isZero();

        Long cooldownCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM study_room_video_request_cooldowns
                WHERE room_id = ?
                  AND member_id = ?
                """,
                Long.class,
                roomId,
                memberId
        );

        assertThat(cooldownCount).isZero();
    }

    @Test
    void add_secondRequestWithin30Seconds_returns429() {

        String videoA = "ccccccccccc";
        String videoB = "ddddddddddd";

        when(youtubeClient.validate(anyString()))
                .thenAnswer(invocation -> {
                    String id = invocation.getArgument(0);

                    return new ValidatedYoutubeVideo(
                            id,
                            "테스트 영상",
                            "테스트 채널",
                            60_000L
                    );
                });

        // 첫 번째 신청
        playlistService.add(
                roomId,
                memberId,
                new StudyRoomPlaylistDtos.AddRequest(
                        "https://www.youtube.com/watch?v=" + videoA
                )
        );

        // 즉시 두 번째 신청
        assertThatThrownBy(() ->
                playlistService.add(
                        roomId,
                        memberId,
                        new StudyRoomPlaylistDtos.AddRequest(
                                "https://www.youtube.com/watch?v=" + videoB
                        )
                )
        )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException error =
                            (ResponseStatusException) ex;

                    assertThat(error.getStatusCode())
                            .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                });

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(1L);

        // 사전 검사에서 거부되므로
        // 두 번째 영상은 YouTube API까지 도달하지 않는다.
        verify(youtubeClient, never()).validate(videoB);
    }

    @Test
    void add_publicMemberLimit_rejectsFourthVideo() {

        when(youtubeClient.validate(anyString()))
                .thenAnswer(invocation -> {

                    String id = invocation.getArgument(0);

                    return new ValidatedYoutubeVideo(
                            id,
                            "테스트 영상",
                            "테스트 채널",
                            60_000L
                    );
                });

        for (int i = 1; i <= 3; i++) {

            String videoId = String.format("%011d", i);

            playlistService.add(
                    roomId,
                    memberId,
                    new StudyRoomPlaylistDtos.AddRequest(
                            "https://www.youtube.com/watch?v=" + videoId
                    )
            );

            // 다음 신청을 위해 cooldown 경과시킴
            jdbcTemplate.update(
                    """
                    UPDATE study_room_video_request_cooldowns
                    SET last_accepted_at =
                        last_accepted_at - INTERVAL '31 seconds'
                    WHERE room_id = ?
                      AND member_id = ?
                    """,
                    roomId,
                    memberId
            );
        }

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(3L);

        // 네 번째 신청은 개수 제한으로 거부
        assertThatThrownBy(() ->
                playlistService.add(
                        roomId,
                        memberId,
                        new StudyRoomPlaylistDtos.AddRequest(
                                "https://www.youtube.com/watch?v=00000000004"
                        )
                )
        )
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException error =
                            (ResponseStatusException) ex;

                    assertThat(error.getStatusCode())
                            .isEqualTo(HttpStatus.CONFLICT);
                });

        assertThat(playlistRepository.countByRoom_Id(roomId))
                .isEqualTo(3L);

        // 네 번째 요청은 사전 제한에서 차단된다.
        verify(youtubeClient, times(3)).validate(anyString());
    }

    @Test
    void concurrentAdd_sameMember_onlyOneRequestSucceeds()
            throws Exception {

        when(youtubeClient.validate(anyString()))
                .thenAnswer(invocation -> {

                    String id = invocation.getArgument(0);

                    return new ValidatedYoutubeVideo(
                            id,
                            "동시 신청 테스트",
                            "테스트 채널",
                            60_000L
                    );
                });

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {

            Callable<String> taskA = () ->
                    submitVideoWithGate(
                            "eeeeeeeeeee",
                            ready,
                            start
                    );

            Callable<String> taskB = () ->
                    submitVideoWithGate(
                            "fffffffffff",
                            ready,
                            start
                    );

            Future<String> futureA = executor.submit(taskA);
            Future<String> futureB = executor.submit(taskB);

            assertThat(
                    ready.await(10, TimeUnit.SECONDS)
            ).isTrue();

            // 두 요청 동시 출발
            start.countDown();

            String resultA =
                    futureA.get(20, TimeUnit.SECONDS);

            String resultB =
                    futureB.get(20, TimeUnit.SECONDS);

            assertThat(List.of(resultA, resultB))
                    .containsExactlyInAnyOrder(
                            "SUCCESS",
                            "429"
                    );

            // 실제 DB에 하나만 존재
            assertThat(
                    playlistRepository.countByRoom_Id(roomId)
            ).isEqualTo(1L);

            Long cooldownCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM study_room_video_request_cooldowns
                    WHERE room_id = ?
                      AND member_id = ?
                    """,
                    Long.class,
                    roomId,
                    memberId
            );

            assertThat(cooldownCount).isEqualTo(1L);

        } finally {

            start.countDown();
            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();
        }
    }

    private String submitVideoWithGate(
            String videoId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError(
                    "동시 요청 시작 신호 대기 시간 초과"
            );
        }

        try {

            playlistService.add(
                    roomId,
                    memberId,
                    new StudyRoomPlaylistDtos.AddRequest(
                            "https://www.youtube.com/watch?v=" + videoId
                    )
            );

            return "SUCCESS";

        } catch (ResponseStatusException ex) {

            // 한 요청이 먼저 성공하면
            // 다른 요청은 30초 cooldown에 걸려야 한다.
            return String.valueOf(
                    ex.getStatusCode().value()
            );
        }
    }
}