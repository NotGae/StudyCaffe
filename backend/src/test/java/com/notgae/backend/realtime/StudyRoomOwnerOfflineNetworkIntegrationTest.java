package com.notgae.backend.realtime;

import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerOfflineGraceCoordinator;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.repository.*;
import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import com.notgae.backend.studyroom.service.StudyRoomService;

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
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.converter.CompositeMessageConverter;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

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

                // 본 테스트 클래스에서만 이탈 처리를 활성화
                "notgae.playlist.owner-offline.enabled=true",

                // 운영 기본값 30초는 그대로 유지
                "notgae.playlist.owner-offline.grace-seconds=3",
                "notgae.playlist.owner-offline.retry-seconds=1",

                // 완료 스케줄러와 테스트 격리
                "notgae.playlist.completion.enabled=false"
        }
)
@Import(
        StudyRoomOwnerOfflineNetworkIntegrationTest.TestInfrastructure.class
)
class StudyRoomOwnerOfflineNetworkIntegrationTest {

    private static final String VIDEO_ID = "abcdefghijk";
    private static final long START_POSITION_MS = 10_000L;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("owner_offline_test")
                    .withUsername("test")
                    .withPassword("test");

    // =========================================
    // 테스트 전용 Spring 환경
    // =========================================

    @TestConfiguration(proxyBeanMethods = false)
    static class TestInfrastructure {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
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
        public ResponseEntity<Void> issueTestSession(
                @PathVariable UUID memberId,
                HttpServletRequest request
        ) {

            var user = new CustomOAuth2User(
                    memberId,
                    Map.of("sub", "test-user"),
                    List.of(
                            new SimpleGrantedAuthority("ROLE_USER")
                    )
            );

            var auth = new UsernamePasswordAuthenticationToken(
                    user,
                    "N/A",
                    user.getAuthorities()
            );

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(auth);

            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository
                            .SPRING_SECURITY_CONTEXT_KEY,
                    context
            );

            return ResponseEntity.noContent().build();
        }
    }

    // =========================================
    // 의존성
    // =========================================

    @LocalServerPort
    int port;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    StudyRoomPlaylistItemRepository playlistRepository;

    @Autowired
    StudyRoomPlaylistHistoryRepository historyRepository;

    @Autowired
    StudyRoomService roomService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    StudyRoomOwnerConnectionRegistry connectionRegistry;

    @Autowired
    StudyRoomOwnerOfflineGraceCoordinator graceCoordinator;

    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @Autowired
    Clock clock;

    // 기존 네트워크 통합 테스트와 동일한 격리
    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;
    private Long itemId;
    private long initialRevision;

    private ThreadPoolTaskScheduler clientScheduler;
    private WebSocketStompClient stompClient;

    // =========================================
    // Fixture
    // =========================================

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "offline-owner-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "offline-owner-" + suffix
                )
        );

        Member guest = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "offline-guest-" + suffix + "@test.local",
                        "회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "offline-guest-" + suffix
                )
        );

        ownerId = owner.getId();
        guestId = guest.getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "방장 이탈 통합 테스트",
                        "STOMP 및 DB 정합성",
                        3
                )
        ).id();

        roomService.join(roomId, guestId);

        // 실 DB에 자동재생 중인 영상 한 개 준비
        transactionTemplate.executeWithoutResult(tx -> {

            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            room.changeWatchEnabled(true);
            room.enableAutoPlayback();

            Member requester =
                    memberRepository.getReferenceById(ownerId);

            StudyRoomPlaylistItem item =
                    StudyRoomPlaylistItem.of(
                            room,
                            requester,
                            VIDEO_ID,
                            0L
                    );

            item.setValidatedMetadata(
                    120_000L,
                    "방장 이탈 테스트 영상",
                    "테스트 채널"
            );

            playlistRepository.saveAndFlush(item);

            Instant now = Instant.now(clock);

            item.markPlaying(now);
            room.changePlaybackItem(item);

            room.startPlayback(
                    VIDEO_ID,
                    START_POSITION_MS,
                    now
            );

            roomRepository.flush();
            playlistRepository.flush();

            itemId = item.getId();
            initialRevision = room.playbackRevision();
        });

        clientScheduler = new ThreadPoolTaskScheduler();
        clientScheduler.setPoolSize(1);
        clientScheduler.setThreadNamePrefix("offline-stomp-test-");
        clientScheduler.initialize();

        stompClient = new WebSocketStompClient(
                new StandardWebSocketClient()
        );

        stompClient.setMessageConverter(
                new CompositeMessageConverter(
                        List.of(
                                new StringMessageConverter(),
                                new SimpleMessageConverter()
                        )
                )
        );

        stompClient.setTaskScheduler(clientScheduler);
    }

    @AfterEach
    void tearDown() {
        if (stompClient != null) {
            stompClient.stop();
        }

        if (clientScheduler != null) {
            clientScheduler.shutdown();
        }
    }

    // =========================================
    // 테스트용 OAuth2 세션 발급
    // =========================================

    private String testSessionCookie(UUID memberId)
            throws Exception {

        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:" + port
                                        + "/__test/session/" + memberId
                        )
                )
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<Void> response =
                HttpClient.newHttpClient().send(
                        withCsrf(request),
                        HttpResponse.BodyHandlers.discarding()
                );

        assertThat(response.statusCode()).isEqualTo(204);

        return response.headers()
                .allValues("set-cookie")
                .stream()
                .map(value -> value.split(";", 2)[0])
                .filter(value -> value.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow();
    }

    // =========================================
    // 실제 STOMP 연결
    // =========================================

    private StompSession connect(String cookie)
            throws Exception {

        WebSocketHttpHeaders headers =
                new WebSocketHttpHeaders();

        headers.add(HttpHeaders.COOKIE, cookie);
        headers.setOrigin("http://localhost:" + port);

        StompHeaders connectHeaders = new StompHeaders();

        connectHeaders.setHeartbeat(
                new long[]{0, 0}
        );

        return stompClient.connectAsync(
                "ws://localhost:" + port + "/ws",
                headers,
                connectHeaders,
                new StompSessionHandlerAdapter() {}
        ).get(10, TimeUnit.SECONDS);
    }

    private void close(StompSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }

        try {
            session.disconnect();
        } catch (RuntimeException ignored) {
            // 종료 경합으로 이미 소켓이 닫힌 경우 정리용 호출은 무시
        }
    }

    private void await(
            String description,
            BooleanSupplier condition
    ) throws InterruptedException {

        long deadline = System.nanoTime()
                + Duration.ofSeconds(10).toNanos();

        while (System.nanoTime() < deadline) {

            if (condition.getAsBoolean()) {
                return;
            }

            Thread.sleep(50);
        }

        assertThat(condition.getAsBoolean())
                .as(description)
                .isTrue();
    }

    private void awaitOwnerConnections(int count)
            throws InterruptedException {

        await(
                "방장의 STOMP 연결 수가 " + count + "이어야 합니다.",
                () -> connectionRegistry.connectionCount(ownerId)
                        == count
        );
    }

    private StudyRoom loadRoom() {
        return roomRepository.findById(roomId).orElseThrow();
    }

    // =========================================
    // STOMP 재생 이벤트 구독 준비
    // =========================================

    private BlockingQueue<String> subscribePlayback(
            StompSession session
    ) throws InterruptedException {

        String destination =
                "/topic/rooms/" + roomId + "/playback";

        String probe = "__ready__:" + UUID.randomUUID();

        var ready = new java.util.concurrent.CountDownLatch(1);

        BlockingQueue<String> inbox =
                new LinkedBlockingQueue<>();

        session.subscribe(
                destination,
                new StompFrameHandler() {

                    @Override
                    public Type getPayloadType(StompHeaders headers) {
                        return byte[].class;
                    }

                    @Override
                    public void handleFrame(
                            StompHeaders headers,
                            Object payload
                    ) {
                        String message = new String(
                                (byte[]) payload,
                                StandardCharsets.UTF_8
                        );

                        if (probe.equals(message)) {
                            ready.countDown();
                        } else {
                            inbox.offer(message);
                        }
                    }
                }
        );

        for (int i = 0; i < 25; i++) {

            messagingTemplate.convertAndSend(
                    destination,
                    probe
            );

            if (ready.await(
                    200,
                    TimeUnit.MILLISECONDS
            )) {
                break;
            }
        }

        assertThat(ready.getCount())
                .as("재생 STOMP 구독이 준비되어야 합니다.")
                .isZero();

        return inbox;
    }

    // =========================================
    // 1. 유예 시간 안에 복귀
    // =========================================

    @Test
    void reconnectWithinGrace_keepsPlaybackRunning()
            throws Exception {

        String cookie = testSessionCookie(ownerId);

        StompSession first = null;
        StompSession reconnected = null;

        try {
            first = connect(cookie);
            awaitOwnerConnections(1);

            // 방장의 마지막 연결 종료
            first.disconnect();

            awaitOwnerConnections(0);

            await(
                    "유예 작업이 예약되어야 합니다.",
                    () -> graceCoordinator.hasPending(roomId)
            );

            // 3초 이내 재접속
            reconnected = connect(cookie);

            awaitOwnerConnections(1);

            await(
                    "재접속 후 유예 예약이 취소되어야 합니다.",
                    () -> !graceCoordinator.hasPending(roomId)
            );

            // 원래 3초 유예가 만료될 시간 이후까지 확인
            Thread.sleep(3500);

            StudyRoom room = loadRoom();

            assertThat(
                    room.playbackSnapshot(Instant.now(clock)).status()
            ).isEqualTo(StudyRoomPlaybackStatus.PLAYING);

            assertThat(room.isAutoPlaybackEnabled()).isTrue();

            assertThat(room.getPlaybackStopReason())
                    .isEqualTo(StudyRoomPlaybackStopReason.NONE);

            assertThat(room.playbackRevision())
                    .isEqualTo(initialRevision);

        } finally {
            close(first);
            close(reconnected);
        }
    }

    // =========================================
    // 2. 유예 만료 -> PAUSED -> 방장 복귀
    // =========================================

    @Test
    void offlineGrace_pausesThenReconnectDoesNotResume()
            throws Exception {

        String ownerCookie = testSessionCookie(ownerId);
        String guestCookie = testSessionCookie(guestId);

        StompSession owner = null;
        StompSession guest = null;
        StompSession reconnected = null;

        try {
            owner = connect(ownerCookie);
            guest = connect(guestCookie);

            awaitOwnerConnections(1);

            // 실제 다른 회원의 STOMP 연결에서 이벤트 수신
            BlockingQueue<String> events =
                    subscribePlayback(guest);

            owner.disconnect();

            awaitOwnerConnections(0);

            await(
                    "방장 이탈 유예가 예약되어야 합니다.",
                    () -> graceCoordinator.hasPending(roomId)
            );

            // 실제 스케줄러 + DB 트랜잭션 완료 대기
            await(
                    "방장 유예 만료 후 영상이 PAUSED가 되어야 합니다.",
                    () -> {
                        StudyRoom room = loadRoom();

                        return room.playbackSnapshot(
                                Instant.now(clock)
                        ).status() == StudyRoomPlaybackStatus.PAUSED
                                && !room.isAutoPlaybackEnabled();
                    }
            );

            StudyRoom pausedRoom = loadRoom();

            var paused =
                    pausedRoom.playbackSnapshot(Instant.now(clock));

            assertThat(pausedRoom.getPlaybackStopReason())
                    .isEqualTo(
                            StudyRoomPlaybackStopReason.OWNER_OFFLINE
                    );

            assertThat(pausedRoom.playbackRevision())
                    .isEqualTo(initialRevision + 1);

            assertThat(paused.videoId()).isEqualTo(VIDEO_ID);
            assertThat(paused.anchorAt()).isNull();

            assertThat(paused.currentPositionMs())
                    .isGreaterThanOrEqualTo(START_POSITION_MS)
                    .isLessThan(120_000L);

            // 현재 영상과 대기열 보존
            assertThat(pausedRoom.getPlaybackItem())
                    .isNotNull();

            assertThat(pausedRoom.getPlaybackItem().getId())
                    .isEqualTo(itemId);

            assertThat(
                    playlistRepository.findById(itemId)
                            .orElseThrow()
                            .getQueueStatus()
            ).isEqualTo(StudyRoomQueueStatus.PLAYING);

            assertThat(historyRepository.findByOriginalItemId(itemId))
                    .isEmpty();

            // 커밋 이후 변경 알림이 도착해야 함
            String message = events.poll(
                    10,
                    TimeUnit.SECONDS
            );

            assertThat(message)
                    .contains("PLAYBACK_CHANGED")
                    .contains("\"revision\":" + (initialRevision + 1));

            long pausedPosition = paused.currentPositionMs();

            // 일시정지 후 시간이 지나도 위치는 고정
            Thread.sleep(350);

            assertThat(
                    loadRoom().playbackSnapshot(
                            Instant.now(clock)
                    ).currentPositionMs()
            ).isEqualTo(pausedPosition);

            // 방장 재접속
            reconnected = connect(ownerCookie);
            awaitOwnerConnections(1);

            // 재접속만으로는 자동재생이 복구되지 않아야 함
            Thread.sleep(350);

            StudyRoom returnedRoom = loadRoom();

            assertThat(
                    returnedRoom.playbackSnapshot(
                            Instant.now(clock)
                    ).status()
            ).isEqualTo(StudyRoomPlaybackStatus.PAUSED);

            assertThat(
                    returnedRoom.playbackSnapshot(
                            Instant.now(clock)
                    ).currentPositionMs()
            ).isEqualTo(pausedPosition);

            assertThat(returnedRoom.isAutoPlaybackEnabled())
                    .isFalse();

            assertThat(returnedRoom.playbackRevision())
                    .isEqualTo(initialRevision + 1);

        } finally {
            close(owner);
            close(guest);
            close(reconnected);
        }
    }

    // =========================================
    // 3. 두 탭 중 하나만 종료
    // =========================================

    @Test
    void oneOfTwoTabsDisconnected_doesNotPause()
            throws Exception {

        String cookie = testSessionCookie(ownerId);

        StompSession first = null;
        StompSession second = null;

        try {
            first = connect(cookie);
            second = connect(cookie);

            awaitOwnerConnections(2);

            first.disconnect();

            awaitOwnerConnections(1);

            // 남은 연결이 있으므로 유예 예약 자체가 없어야 함
            assertThat(graceCoordinator.hasPending(roomId))
                    .isFalse();

            Thread.sleep(3500);

            StudyRoom room = loadRoom();

            assertThat(
                    room.playbackSnapshot(Instant.now(clock)).status()
            ).isEqualTo(StudyRoomPlaybackStatus.PLAYING);

            assertThat(room.isAutoPlaybackEnabled()).isTrue();

            assertThat(room.playbackRevision())
                    .isEqualTo(initialRevision);

        } finally {
            close(first);
            close(second);
        }
    }

    // =========================================
    // 4. 이미 PAUSED였다면 위치와 revision 보존
    // =========================================

    @Test
    void alreadyPaused_offlineDisablesAutoWithoutNewPlaybackRevision()
            throws Exception {

        // 방장이 이탈하기 전에 이미 PAUSED 상태
        transactionTemplate.executeWithoutResult(tx -> {
            StudyRoom room = roomRepository
                    .findByIdForUpdate(roomId)
                    .orElseThrow();

            room.pausePlayback(Instant.now(clock));
        });

        StudyRoom beforeRoom = loadRoom();

        long previousRevision = beforeRoom.playbackRevision();
        long previousPosition =
                beforeRoom.playbackSnapshot(
                        Instant.now(clock)
                ).currentPositionMs();

        StompSession owner = null;

        try {
            owner = connect(testSessionCookie(ownerId));
            awaitOwnerConnections(1);

            owner.disconnect();
            awaitOwnerConnections(0);

            await(
                    "이미 PAUSED인 경우에도 자동재생이 중지되어야 합니다.",
                    () -> !loadRoom().isAutoPlaybackEnabled()
            );

            StudyRoom room = loadRoom();

            assertThat(
                    room.playbackSnapshot(Instant.now(clock)).status()
            ).isEqualTo(StudyRoomPlaybackStatus.PAUSED);

            assertThat(
                    room.playbackSnapshot(Instant.now(clock))
                            .currentPositionMs()
            ).isEqualTo(previousPosition);

            assertThat(room.playbackRevision())
                    .isEqualTo(previousRevision);

            assertThat(room.getPlaybackStopReason())
                    .isEqualTo(StudyRoomPlaybackStopReason.OWNER_OFFLINE);

            assertThat(room.getPlaybackItem())
                    .isNotNull();

        } finally {
            close(owner);
        }
    }
}
