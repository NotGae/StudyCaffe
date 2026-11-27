
package com.notgae.backend.studyroom.controller;

import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.repository.*;
import com.notgae.backend.studyroom.service.*;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.http.*;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test",
                "spring.security.oauth2.client.registration.google.client-secret=test",
                "spring.security.oauth2.client.registration.naver.client-id=test",
                "spring.security.oauth2.client.registration.naver.client-secret=test",
                "notgae.playlist.completion.enabled=false",
                "notgae.playlist.owner-offline.enabled=false"
        }
)
@Import(StudyRoomAutoPlaybackRevisionIntegrationTest.TestConfig.class)
class StudyRoomAutoPlaybackRevisionIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("auto_revision_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }

        @Bean
        TestSessionController testSessionController() {
            return new TestSessionController();
        }

        @Bean
        @org.springframework.core.annotation.Order(0)
        org.springframework.security.web.SecurityFilterChain testSessionEndpoints(
                org.springframework.security.config.annotation.web.builders.HttpSecurity http) throws Exception {
            return http
                    .securityMatcher("/__test/**")
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .build();
        }
    }

    @RestController
    public static class TestSessionController {

        @PostMapping("/__test/session/{memberId}")
        public ResponseEntity<Void> login(
                @PathVariable UUID memberId,
                HttpServletRequest request
        ) {
            var user = new CustomOAuth2User(
                    memberId,
                    Map.of("sub", "test-user"),
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );

            var authentication =
                    new UsernamePasswordAuthenticationToken(
                            user,
                            "N/A",
                            user.getAuthorities()
                    );

            var context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository
                            .SPRING_SECURITY_CONTEXT_KEY,
                    context
            );

            return ResponseEntity.noContent().build();
        }
    }

    @LocalServerPort
    int port;

    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomRepository roomRepository;
    @Autowired StudyRoomPlaylistItemRepository playlistRepository;
    @Autowired StudyRoomPlaylistHistoryRepository historyRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomOwnerConnectionRegistry registry;
    @Autowired TransactionTemplate transactionTemplate;
    @Autowired Clock clock;
    @Autowired StudyRoomAutoPlaybackTxService txService;
    @Autowired StudyRoomStartupRecoveryTxService recoveryTxService;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;

    private String ownerCookie;
    private String guestCookie;
    private String connectionId;

    private String apiPath() {
        return "/api/study-rooms/" + roomId + "/auto-playback";
    }

    @BeforeEach
    void setUp() throws Exception {

        ownerId = createMember("owner").getId();
        guestId = createMember("guest").getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "Auto revision 통합 테스트",
                        "PostgreSQL 동시성 검증",
                        5,
                        StudyRoomVisibility.PUBLIC,
                        null
                )
        ).id();

        roomService.join(roomId, guestId);

        transactionTemplate.executeWithoutResult(tx -> {
            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            room.changeWatchEnabled(true);
        });

        ownerCookie = issueCookie(ownerId);
        guestCookie = issueCookie(guestId);

        // 실제 HTTP 명령은 Registry 온라인 가드를 통과해야 한다.
        // 이 테스트는 STOMP 네트워크가 아닌 API/DB 통합 테스트이므로
        // 방장 세션을 Registry에 직접 등록한다.
        connectionId = "auto-revision-" + UUID.randomUUID();
        registry.connected(connectionId, ownerId);
    }

    @AfterEach
    void tearDown() {
        if (connectionId != null) {
            registry.disconnected(connectionId);
        }
    }

    private Member createMember(String prefix) {

        String suffix = UUID.randomUUID().toString();

        return memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        prefix + "-" + suffix + "@test.local",
                        prefix,
                        null,
                        OAuthProvider.GOOGLE,
                        prefix + "-" + suffix
                )
        );
    }

    private String issueCookie(UUID memberId) throws Exception {

        HttpResponse<String> response = request(
                "POST",
                "/__test/session/" + memberId,
                null,
                null,
                null,
                null
        );

        assertThat(response.statusCode()).isEqualTo(204);

        return response.headers()
                .allValues("set-cookie")
                .stream()
                .map(cookie -> cookie.split(";", 2)[0])
                .filter(cookie -> cookie.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow();
    }

    private HttpResponse<String> request(
            String method,
            String path,
            String cookie,
            Long playbackRevision,
            Long autoRevision,
            String body
    ) throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + path)
        );

        if (cookie != null) {
            builder.header("Cookie", cookie);
        }

        if (playbackRevision != null) {
            builder.header(
                    "X-Playback-Revision",
                    String.valueOf(playbackRevision)
            );
        }

        if (autoRevision != null) {
            builder.header(
                    "X-Auto-Playback-Revision",
                    String.valueOf(autoRevision)
            );
        }

        if (body != null) {
            builder.header("Content-Type", "application/json");
        }

        if ("GET".equals(method)) {
            builder.GET();
        } else {
            builder.method(
                    method,
                    body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body)
            );
        }

        return httpClient.send(
                withCsrf(builder.build()),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private HttpResponse<String> post(
            String action,
            String cookie,
            long playbackRevision,
            long autoRevision
    ) throws Exception {
        return request(
                "POST",
                apiPath() + "/" + action,
                cookie,
                playbackRevision,
                autoRevision,
                null
        );
    }

    private StudyRoom loadRoom() {
        return roomRepository.findById(roomId).orElseThrow();
    }

    /**
     * 현재 재생 영상이 있는 상태를 DB에 준비한다.
     * YouTube Data API 호출 없이 서비스의 상태 전환만 검증한다.
     */
    private Long preparePlayingItem() {

        return transactionTemplate.execute(tx -> {

            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            Member owner = memberRepository
                    .getReferenceById(ownerId);

            StudyRoomPlaylistItem item =
                    StudyRoomPlaylistItem.of(
                            room,
                            owner,
                            "abcdefghijk",
                            0L
                    );

            item.setValidatedMetadata(
                    120_000L,
                    "재생 테스트 영상",
                    "테스트 채널"
            );

            playlistRepository.saveAndFlush(item);

            Instant startedAt = Instant.now(clock)
                    .minusSeconds(5);

            item.markPlaying(startedAt);

            room.changePlaybackItem(item);
            room.enableAutoPlayback();
            room.startPlayback(item.getVideoId(), 0L, startedAt);

            roomRepository.flush();
            playlistRepository.flush();

            return item.getId();
        });
    }

    // ========================================
    // 1. 자동재생 설정 revision 증가
    // ========================================

    @Test
    void startAndStop_incrementOnlyAutoRevisionWhenIdle()
            throws Exception {

        var started = post("start", ownerCookie, 0L, 0L);

        assertThat(started.statusCode()).isEqualTo(200);
        assertThat(started.body())
                .contains("\"autoPlaybackEnabled\":true")
                .contains("\"revision\":0")
                .contains("\"autoPlaybackRevision\":1");

        // 가입 회원도 설정 조회 가능
        var guestView = request(
                "GET", apiPath(), guestCookie,
                null, null, null
        );

        assertThat(guestView.statusCode()).isEqualTo(200);
        assertThat(guestView.body())
                .contains("\"autoPlaybackRevision\":1");

        var stopped = post("stop", ownerCookie, 0L, 1L);

        assertThat(stopped.statusCode()).isEqualTo(200);
        assertThat(stopped.body())
                .contains("\"autoPlaybackEnabled\":false")
                .contains("\"revision\":0")
                .contains("\"autoPlaybackRevision\":2");

        StudyRoom room = loadRoom();

        assertThat(room.playbackRevision()).isZero();
        assertThat(room.getAutoPlaybackRevision()).isEqualTo(2L);
        assertThat(room.isAutoPlaybackEnabled()).isFalse();
        assertThat(room.getPlaybackStopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.MANUAL);
    }

    // ========================================
    // 2. 과거 설정 revision 거부
    // ========================================

    @Test
    void staleAutoRevision_returns409_withoutChangingState()
            throws Exception {

        assertThat(post("start", ownerCookie, 0L, 0L).statusCode())
                .isEqualTo(200);

        var stale = post("stop", ownerCookie, 0L, 0L);

        assertThat(stale.statusCode()).isEqualTo(409);

        StudyRoom room = loadRoom();

        assertThat(room.isAutoPlaybackEnabled()).isTrue();
        assertThat(room.getAutoPlaybackRevision()).isEqualTo(1L);
        assertThat(room.playbackRevision()).isZero();
    }

    // ========================================
    // 3. 필수 헤더 누락
    // ========================================

    @Test
    void missingAutoRevisionHeader_returns400()
            throws Exception {

        var response = request(
                "POST",
                apiPath() + "/start",
                ownerCookie,
                0L,
                null,
                null
        );

        assertThat(response.statusCode()).isEqualTo(400);

        assertThat(loadRoom().getAutoPlaybackRevision())
                .isZero();
    }

    // ========================================
    // 4. 실제 HTTP 동시성 테스트
    // ========================================

    @Test
    void concurrentStarts_sameRevisions_onlyOneSucceeds()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch gate = new CountDownLatch(1);

        try {
            Callable<Integer> task = () -> {
                ready.countDown();
                if (!gate.await(10, TimeUnit.SECONDS)) {
                    throw new AssertionError("시작 신호 대기 초과");
                }

                return post(
                        "start",
                        ownerCookie,
                        0L,
                        0L
                ).statusCode();
            };

            Future<Integer> first = executor.submit(task);
            Future<Integer> second = executor.submit(task);

            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            gate.countDown();

            int firstStatus = first.get(20, TimeUnit.SECONDS);
            int secondStatus = second.get(20, TimeUnit.SECONDS);

            assertThat(List.of(firstStatus, secondStatus))
                    .containsExactlyInAnyOrder(200, 409);

            StudyRoom room = loadRoom();

            assertThat(room.isAutoPlaybackEnabled()).isTrue();

            // 실제로 한 요청만 설정을 변경해야 한다.
            assertThat(room.getAutoPlaybackRevision())
                    .isEqualTo(1L);

            assertThat(room.playbackRevision()).isZero();

        } finally {
            gate.countDown();
            executor.shutdownNow();
        }
    }

    // ========================================
    // 5. PLAYING -> PAUSED -> PLAYING
    // ========================================

    @Test
    void stopAndResume_preservesPlayingItemAndBothRevisions()
            throws Exception {

        Long itemId = preparePlayingItem();

        // 준비된 상태: playbackRevision=1, autoRevision=1
        var stopped = post("stop", ownerCookie, 1L, 1L);

        assertThat(stopped.statusCode()).isEqualTo(200);
        assertThat(stopped.body())
                .contains("\"status\":\"PAUSED\"")
                .contains("\"revision\":2")
                .contains("\"autoPlaybackRevision\":2");

        StudyRoom paused = loadRoom();

        assertThat(paused.getPlaybackItem().getId())
                .isEqualTo(itemId);

        assertThat(paused.getPlaybackStopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.MANUAL);

        long position = paused.playbackSnapshot(
                Instant.now(clock)
        ).currentPositionMs();

        // 변경 전 revision을 사용하면 거부
        assertThat(
                post("start", ownerCookie, 1L, 1L).statusCode()
        ).isEqualTo(409);

        // 최신 revision으로 이어 재생
        var resumed = post("start", ownerCookie, 2L, 2L);

        assertThat(resumed.statusCode()).isEqualTo(200);
        assertThat(resumed.body())
                .contains("\"status\":\"PLAYING\"")
                .contains("\"revision\":3")
                .contains("\"autoPlaybackRevision\":3");

        StudyRoom playing = loadRoom();

        assertThat(playing.getPlaybackItem().getId())
                .isEqualTo(itemId);

        assertThat(playing.playbackSnapshot(Instant.now(clock))
                .currentPositionMs())
                .isGreaterThanOrEqualTo(position);
    }

    // ========================================
    // 6. 건너뛰기 이력
    // ========================================

    @Test
    void skip_savesHistory_andKeepsAutoEnabled()
            throws Exception {

        Long itemId = preparePlayingItem();

        var response = post("skip", ownerCookie, 1L, 1L);

        assertThat(response.statusCode()).isEqualTo(200);

        assertThat(playlistRepository.findById(itemId))
                .isEmpty();

        assertThat(historyRepository
                .findByOriginalItemId(itemId)
                .orElseThrow()
                .getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);

        StudyRoom room = loadRoom();

        assertThat(room.isAutoPlaybackEnabled()).isTrue();
        assertThat(room.getAutoPlaybackRevision())
                .isEqualTo(1L);

        assertThat(room.playbackRevision())
                .isEqualTo(2L);

        assertThat(room.getPlaybackItem()).isNull();
    }

    @Test
    void concurrentTransactions_sameAutoRevision_onlyOneCommits()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch gate = new CountDownLatch(1);

        try {

            Callable<Integer> task = () -> {

                ready.countDown();

                if (!gate.await(10, TimeUnit.SECONDS)) {
                    throw new AssertionError("트랜잭션 시작 대기 초과");
                }

                try {

                    txService.start(
                            roomId,
                            ownerId,
                            0L,
                            0L
                    );

                    return 200;

                } catch (org.springframework.web.server
                                 .ResponseStatusException ex) {

                    return ex.getStatusCode().value();
                }
            };

            Future<Integer> first = executor.submit(task);
            Future<Integer> second = executor.submit(task);

            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            gate.countDown();

            int firstStatus =
                    first.get(20, TimeUnit.SECONDS);

            int secondStatus =
                    second.get(20, TimeUnit.SECONDS);

            assertThat(List.of(firstStatus, secondStatus))
                    .containsExactlyInAnyOrder(200, 409);

            StudyRoom room = loadRoom();

            assertThat(room.isAutoPlaybackEnabled()).isTrue();
            assertThat(room.getAutoPlaybackRevision()).isEqualTo(1L);
            assertThat(room.playbackRevision()).isZero();

        } finally {
            gate.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void restartRecovery_preservesPlaybackItemAndQueue()
            throws Exception {

        // 기존 Fixture:
        // PLAYING / auto ON / revision 1
        Long itemId = preparePlayingItem();

        StudyRoom before = loadRoom();

        assertThat(before.playbackRevision()).isEqualTo(1L);
        assertThat(before.getAutoPlaybackRevision()).isEqualTo(1L);

        assertThat(before.playbackSnapshot(
                Instant.now(clock)
        ).status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        // 실제 PostgreSQL 트랜잭션을 통한 복구
        boolean changed = recoveryTxService.recoverOne(roomId);

        assertThat(changed).isTrue();

        // DB에서 다시 조회
        StudyRoom recovered = loadRoom();

        var snapshot = recovered.playbackSnapshot(
                Instant.now(clock)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(snapshot.videoId())
                .isEqualTo("abcdefghijk");

        // preparePlayingItem()은 기준 위치 0으로 시작하므로
        // 서버 중단 구간을 포함하지 않고 0으로 복원
        assertThat(snapshot.currentPositionMs()).isZero();

        assertThat(snapshot.anchorAt()).isNull();

        assertThat(recovered.isAutoPlaybackEnabled()).isFalse();

        assertThat(recovered.getPlaybackStopReason())
                .isEqualTo(
                        StudyRoomPlaybackStopReason.OWNER_OFFLINE
                );

        // 두 revision 모두 증가
        assertThat(recovered.playbackRevision())
                .isEqualTo(2L);

        assertThat(recovered.getAutoPlaybackRevision())
                .isEqualTo(2L);

        // 현재 영상 연결 유지
        assertThat(recovered.getPlaybackItem()).isNotNull();

        assertThat(recovered.getPlaybackItem().getId())
                .isEqualTo(itemId);

        // 재생목록에서도 제거되지 않음
        assertThat(playlistRepository.findById(itemId))
                .isPresent();

        assertThat(
                playlistRepository.findById(itemId)
                        .orElseThrow()
                        .getQueueStatus()
        ).isEqualTo(StudyRoomQueueStatus.PLAYING);

        // COMPLETED 또는 SKIPPED 이력으로 이동하지 않음
        assertThat(
                historyRepository.findByOriginalItemId(itemId)
        ).isEmpty();
    }

    @Test
    void restartRecovery_isIdempotentInPostgreSQL()
            throws Exception {

        Long itemId = preparePlayingItem();

        assertThat(recoveryTxService.recoverOne(roomId))
                .isTrue();

        StudyRoom first = loadRoom();

        long playbackRevision = first.playbackRevision();
        long autoRevision = first.getAutoPlaybackRevision();

        assertThat(recoveryTxService.recoverOne(roomId))
                .isFalse();

        StudyRoom second = loadRoom();

        assertThat(second.playbackRevision())
                .isEqualTo(playbackRevision);

        assertThat(second.getAutoPlaybackRevision())
                .isEqualTo(autoRevision);

        assertThat(second.playbackSnapshot(
                Instant.now(clock)
        ).status()).isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(second.getPlaybackItem().getId())
                .isEqualTo(itemId);

        assertThat(playlistRepository.findById(itemId))
                .isPresent();
    }

    @Test
    void restartRecovery_requiresExplicitOwnerStart()
            throws Exception {

        Long itemId = preparePlayingItem();

        recoveryTxService.recoverOne(roomId);

        // Registry에는 방장 연결이 있어도
        // 재접속만으로 DB 재생 상태가 변경되지 않는다.
        StudyRoom paused = loadRoom();

        assertThat(paused.playbackSnapshot(
                Instant.now(clock)
        ).status()).isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(paused.isAutoPlaybackEnabled()).isFalse();

        // 복구 후 최신 revision 사용
        long playbackRevision = paused.playbackRevision();
        long autoRevision = paused.getAutoPlaybackRevision();

        assertThat(playbackRevision).isEqualTo(2L);
        assertThat(autoRevision).isEqualTo(2L);

        // 방장의 명시적인 자동재생 시작 요청
        var response = post(
                "start",
                ownerCookie,
                playbackRevision,
                autoRevision
        );

        assertThat(response.statusCode()).isEqualTo(200);

        StudyRoom resumed = loadRoom();

        assertThat(resumed.playbackSnapshot(
                Instant.now(clock)
        ).status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(resumed.isAutoPlaybackEnabled()).isTrue();

        assertThat(resumed.getPlaybackStopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.NONE);

        assertThat(resumed.getPlaybackItem().getId())
                .isEqualTo(itemId);

        assertThat(resumed.playbackRevision()).isEqualTo(3L);
        assertThat(resumed.getAutoPlaybackRevision()).isEqualTo(3L);
    }
}
