package com.notgae.backend.realtime;

import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.repository.StudyRoomBanRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import com.notgae.backend.studyroom.service.StudyRoomModerationService;
import com.notgae.backend.studyroom.service.StudyRoomService;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.service.StudySessionService;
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
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.converter.CompositeMessageConverter;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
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
import org.springframework.web.server.ResponseStatusException;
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
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 실제 PostgreSQL + HTTP 세션 + WebSocket/STOMP를 사용한다.
 * @Transactional 테스트 클래스/메서드를 사용하지 않는다: 서비스 COMMIT과 AFTER_COMMIT을 검증하기 위해서다.
 * Redis 비밀번호 제한기는 이 테스트의 대상이 아니므로 MockitoBean으로 대체한다.
 */
@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
        }
)
@Import(StudyRoomModerationStompIntegrationTest.TestInfrastructure.class)
class StudyRoomModerationStompIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("moderation_stomp_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestInfrastructure {
        @Bean
        @Primary
        CacheManager moderationTestCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }

        @Bean
        TestSessionController moderationTestSessionController() {
            return new TestSessionController();
        }

        @Bean
        @org.springframework.core.annotation.Order(0)
        org.springframework.security.web.SecurityFilterChain moderationTestSessionEndpoints(
                org.springframework.security.config.annotation.web.builders.HttpSecurity http) throws Exception {
            return http
                    .securityMatcher("/__test/**")
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .build();
        }
    }

    /** 테스트에서만 사용. 실제 운영 Controller에 추가 금지. */
    @RestController
    public static class TestSessionController {
        @PostMapping("/__test/session/{memberId}")
        public ResponseEntity<Void> issueTestSession(
                @PathVariable UUID memberId,
                HttpServletRequest request
        ) {
            var user = new CustomOAuth2User(
                    memberId, Map.of("sub", "test-user"),
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            var auth = new UsernamePasswordAuthenticationToken(
                    user, "N/A", user.getAuthorities()
            );
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    context
            );
            return ResponseEntity.noContent().build();
        }
    }

    @LocalServerPort int port;
    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomModerationService moderationService;
    @Autowired StudyRoomMemberRepository roomMemberRepository;
    @Autowired StudyRoomBanRepository banRepository;
    @Autowired StudySessionRepository studySessionRepository;
    @Autowired StudySessionService studySessionService;
    @Autowired SimpMessagingTemplate messagingTemplate;
    @Autowired TransactionTemplate transactionTemplate;

    // 이 테스트는 공개방만 다루며 Redis 기반 private-room limiter가 필요 없다.
    @MockitoBean RoomJoinAttemptLimiter roomJoinAttemptLimiter;

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;
    private WebSocketStompClient stompClient;
    private ThreadPoolTaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        Member owner = createMember("owner-" + suffix, "방장");
        Member guest = createMember("guest-" + suffix, "참가자");
        ownerId = owner.getId();
        guestId = guest.getId();

        roomId = roomService.create(ownerId,
                new StudyRoomCreateRequest("강퇴/밴 STOMP 통합", "실제 네트워크", 5)).id();
        roomService.join(roomId, guestId);

        scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("moderation-stomp-");
        scheduler.initialize();
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new CompositeMessageConverter(
                List.of(new StringMessageConverter(), new SimpleMessageConverter())
        ));
        stompClient.setTaskScheduler(scheduler);
    }

    @AfterEach
    void tearDown() {
        if (stompClient != null) stompClient.stop();
        if (scheduler != null) scheduler.shutdown();
    }

    private Member createMember(String suffix, String name) {
        return memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        suffix + "@test.local", name, null,
                        OAuthProvider.GOOGLE, suffix
                )
        );
    }

    private String testSessionCookie(UUID memberId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/__test/session/" + memberId)
        ).POST(HttpRequest.BodyPublishers.noBody()).build();

        HttpResponse<Void> response = HttpClient.newHttpClient().send(
                withCsrf(request), HttpResponse.BodyHandlers.discarding()
        );
        assertThat(response.statusCode()).isEqualTo(204);
        return response.headers().allValues("set-cookie").stream()
                .map(value -> value.split(";", 2)[0])
                .filter(value -> value.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("JSESSIONID cookie not issued"));
    }

    private StompSession connect(UUID memberId) throws Exception {
        return connect(memberId, new StompSessionHandlerAdapter() {});
    }

    private StompSession connect(
            UUID memberId,
            StompSessionHandlerAdapter handler
    ) throws Exception {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add(HttpHeaders.COOKIE, testSessionCookie(memberId));
        headers.setOrigin("http://localhost:" + port);
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.setHeartbeat(new long[]{0, 0});
        return stompClient.connectAsync(
                "ws://localhost:" + port + "/ws",
                headers, connectHeaders, handler
        ).get(10, TimeUnit.SECONDS);
    }

    /** SUBSCRIBE 완료를 RECEIPT가 아니라 probe MESSAGE로 확인한다. */
    private BlockingQueue<String> subscribeRosterAndAwaitReady(
            StompSession session
    ) throws InterruptedException {
        String destination = "/topic/rooms/" + roomId + "/members";
        String probe = "__roster_probe__:" + UUID.randomUUID();
        CountDownLatch ready = new CountDownLatch(1);
        BlockingQueue<String> inbox = new LinkedBlockingQueue<>();

        session.subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                String body = new String((byte[]) payload, StandardCharsets.UTF_8);
                if (probe.equals(body)) {
                    ready.countDown();
                } else if (!body.startsWith("__roster_probe__:")) {
                    inbox.offer(body);
                }
            }
        });

        for (int attempt = 0; attempt < 25; attempt++) {
            messagingTemplate.convertAndSend(destination, probe);
            if (ready.await(200, TimeUnit.MILLISECONDS)) break;
        }
        assertThat(ready.getCount())
                .as("/members SUBSCRIBE should receive probe MESSAGE")
                .isZero();
        return inbox;
    }

    private void assertOneRosterEvent(BlockingQueue<String> inbox)
            throws InterruptedException {
        String received = inbox.poll(10, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(received)
                .contains("\"roomId\":" + roomId)
                .contains("\"type\":\"ROSTER_CHANGED\"");
        assertThat(inbox.poll(350, TimeUnit.MILLISECONDS))
                .as("A single moderation action must produce one roster event")
                .isNull();
    }

    private void awaitDisconnected(StompSession session)
            throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (session.isConnected() && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }
        assertThat(session.isConnected())
                .as("Revoked member's existing WebSocket must close")
                .isFalse();
    }

    private void close(StompSession session) {

        if (session == null || !session.isConnected()) {
            return;
        }

        try {
            session.disconnect();

        } catch (MessageDeliveryException ex) {

            Throwable cause = ex.getCause();

            // 서버가 이미 닫은 WebSocket에 대한 중복 종료만 무시
            if (cause instanceof IllegalStateException
                    && cause.getMessage() != null
                    && cause.getMessage().contains(
                    "WebSocket session has been closed"
            )) {
                return;
            }

            throw ex;
        }
    }

    private String studyStatusSnapshot(UUID memberId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/api/study-rooms/"
                                + roomId + "/study-status")
                ).header(HttpHeaders.COOKIE, testSessionCookie(memberId))
                .GET().build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                request, HttpResponse.BodyHandlers.ofString()
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    private Callable<Throwable> concurrentAttempt(
            CountDownLatch ready,
            CountDownLatch start,
            Runnable operation
    ) {
        return () -> {

            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError(
                        "동시성 테스트 시작 신호 타임아웃"
                );
            }

            try {
                operation.run();
                return null;

            } catch (RuntimeException ex) {
                return ex;
            }
        };
    }

    private void assertMayHaveLostMembershipRace(
            Throwable failure
    ) {
        if (failure == null) {
            return;
        }

        assertThat(failure)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        ex -> assertThat(ex.getErrorCode())
                                .isEqualTo(
                                        ErrorCode.ROOM_NOT_JOINED
                                )
                );
    }

    @Test
    void kick_studyingMember_broadcastsRosterAndClosesSocketAndExcludesStudyStatus()
            throws Exception {
        StompSession owner = connect(ownerId);
        StompSession guest = connect(guestId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            Long sessionId = studySessionService.start(roomId, guestId).id();

            moderationService.kick(roomId, ownerId, guestId);

            assertOneRosterEvent(roster);
            awaitDisconnected(guest);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(roomId, guestId))
                    .isFalse();
            assertThat(studySessionRepository.findById(sessionId).orElseThrow().getStatus())
                    .isEqualTo(StudySessionStatus.COMPLETED);
            assertThat(studyStatusSnapshot(ownerId))
                    .contains(ownerId.toString())
                    .doesNotContain(guestId.toString());
        } finally {
            close(owner);
            close(guest);
        }
    }

    @Test
    void ban_pausedMember_broadcastsRosterClosesSocketAndPreservesStudySeconds()
            throws Exception {
        StompSession owner = connect(ownerId);
        StompSession guest = connect(guestId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            Long sessionId = studySessionService.start(roomId, guestId).id();
            long pausedSeconds = studySessionService.pause(sessionId, guestId)
                    .accumulatedSeconds();

            moderationService.ban(roomId, ownerId, guestId);

            assertOneRosterEvent(roster);
            awaitDisconnected(guest);
            assertThat(banRepository.existsByRoom_IdAndMember_Id(roomId, guestId)).isTrue();
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(roomId, guestId)).isFalse();
            var finished = studySessionRepository.findById(sessionId).orElseThrow();
            assertThat(finished.getStatus()).isEqualTo(StudySessionStatus.COMPLETED);
            assertThat(finished.getAccumulatedSeconds()).isEqualTo(pausedSeconds);
            assertThat(studyStatusSnapshot(ownerId)).doesNotContain(guestId.toString());

            assertThatThrownBy(() -> roomService.join(roomId, guestId))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            e -> assertThat(e.getStatusCode().value()).isEqualTo(403));

            // 밴 해제는 자동 복귀가 아니라 재가입 허용이다.
            moderationService.unban(roomId, ownerId, guestId);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(roomId, guestId))
                    .isFalse();
            roomService.join(roomId, guestId);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(roomId, guestId))
                    .isTrue();
        } finally {
            close(owner);
            close(guest);
        }
    }

    @Test
    void kick_rollback_preservesStudyAndMembershipAndSocketWithoutRosterEvent()
            throws Exception {
        StompSession owner = connect(ownerId);
        StompSession guest = connect(guestId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            Long sessionId = studySessionService.start(roomId, guestId).id();
            transactionTemplate.executeWithoutResult(tx -> {
                moderationService.kick(roomId, ownerId, guestId);
                assertThat(guest.isConnected()).isTrue();
                tx.setRollbackOnly();
            });
            assertThat(roster.poll(1, TimeUnit.SECONDS)).isNull();
            assertThat(guest.isConnected()).isTrue();
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(roomId, guestId))
                    .isTrue();
            assertThat(studySessionRepository.findById(sessionId).orElseThrow().getStatus())
                    .isEqualTo(StudySessionStatus.STUDYING);
        } finally {
            close(owner);
            close(guest);
        }
    }

    @Test
    void ban_rollback_doesNotSaveBanOrDisconnectOrPublishRoster()
            throws Exception {
        StompSession owner = connect(ownerId);
        StompSession guest = connect(guestId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            transactionTemplate.executeWithoutResult(tx -> {
                moderationService.ban(roomId, ownerId, guestId);
                assertThat(guest.isConnected()).isTrue();
                tx.setRollbackOnly();
            });
            assertThat(roster.poll(1, TimeUnit.SECONDS)).isNull();
            assertThat(guest.isConnected()).isTrue();
            assertThat(banRepository.existsByRoom_IdAndMember_Id(roomId, guestId))
                    .isFalse();
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(roomId, guestId))
                    .isTrue();
        } finally {
            close(owner);
            close(guest);
        }
    }

    @Test
    void kick_twoGuestTabs_closesBothButBroadcastsOneRosterEvent()
            throws Exception {
        StompSession owner = connect(ownerId);
        StompSession guestTab1 = connect(guestId);
        StompSession guestTab2 = connect(guestId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            moderationService.kick(roomId, ownerId, guestId);
            assertOneRosterEvent(roster);
            awaitDisconnected(guestTab1);
            awaitDisconnected(guestTab2);
            assertThat(owner.isConnected()).isTrue();
        } finally {
            close(owner);
            close(guestTab1);
            close(guestTab2);
        }
    }

    @Test
    void ban_nonJoinedMember_doesNotPublishRosterEvent()
            throws Exception {
        StompSession owner = connect(ownerId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            UUID outsiderId = createMember("outsider-" + UUID.randomUUID(), "미가입자")
                    .getId();
            moderationService.ban(roomId, ownerId, outsiderId);
            assertThat(banRepository.existsByRoom_IdAndMember_Id(roomId, outsiderId))
                    .isTrue();
            assertThat(roster.poll(1, TimeUnit.SECONDS)).isNull();
        } finally {
            close(owner);
        }
    }

    @Test
    void joinAndLeave_broadcastRosterChanges() throws Exception {
        StompSession owner = connect(ownerId);
        try {
            BlockingQueue<String> roster = subscribeRosterAndAwaitReady(owner);
            UUID newcomer = createMember("newcomer-" + UUID.randomUUID(), "신규회원")
                    .getId();
            roomService.join(roomId, newcomer);
            assertOneRosterEvent(roster);
            roomService.leave(roomId, newcomer);
            assertOneRosterEvent(roster);
        } finally {
            close(owner);
        }
    }

    @Test
    void kickedMember_reconnectedSocket_cannotSubscribeToFormerRoom()
            throws Exception {
        moderationService.kick(roomId, ownerId, guestId);
        CountDownLatch denied = new CountDownLatch(1);

        StompSessionHandlerAdapter handler = new StompSessionHandlerAdapter() {
            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                denied.countDown(); // STOMP ERROR frame
            }

            @Override
            public void handleTransportError(
                    StompSession session, Throwable exception
            ) {
                denied.countDown(); // policy close / transport error
            }
        };

        StompSession reconnected = connect(guestId, handler);
        try {
            reconnected.subscribe(
                    "/topic/rooms/" + roomId + "/members",
                    new StompFrameHandler() {
                        @Override
                        public Type getPayloadType(StompHeaders headers) {
                            return byte[].class;
                        }

                        @Override
                        public void handleFrame(
                                StompHeaders headers, Object payload
                        ) {
                            // 정상 수신은 기대하지 않는다.
                        }
                    }
            );
            assertThat(denied.await(10, TimeUnit.SECONDS))
                    .as("Former room /members SUBSCRIBE must be rejected")
                    .isTrue();
        } finally {
            close(reconnected);
        }
    }

    @Test
    void concurrentBanAndLeave_finalStateIsBannedAndNotJoined()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Throwable> banFuture =
                    executor.submit(
                            concurrentAttempt(
                                    ready,
                                    start,
                                    () -> moderationService.ban(
                                            roomId,
                                            ownerId,
                                            guestId
                                    )
                            )
                    );

            Future<Throwable> leaveFuture =
                    executor.submit(
                            concurrentAttempt(
                                    ready,
                                    start,
                                    () -> roomService.leave(
                                            roomId,
                                            guestId
                                    )
                            )
                    );

            assertThat(
                    ready.await(10, TimeUnit.SECONDS)
            ).isTrue();

            start.countDown();

            Throwable banFailure =
                    banFuture.get(20, TimeUnit.SECONDS);

            Throwable leaveFailure =
                    leaveFuture.get(20, TimeUnit.SECONDS);

            // 밴은 요청 순서에 관계없이 성공
            assertThat(banFailure).isNull();

            // 탈퇴는 성공하거나 이미 소속이 제거된 상태
            assertMayHaveLostMembershipRace(leaveFailure);

            // 최종적으로 밴 기록이 남아 있어야 한다.
            assertThat(
                    banRepository.existsByRoom_IdAndMember_Id(
                            roomId,
                            guestId
                    )
            ).isTrue();

            // 소속 관계는 반드시 제거
            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    guestId
                            )
            ).isFalse();

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentKickAndBan_onlyOneRosterEventAndFinalBan()
            throws Exception {

        StompSession owner = connect(ownerId);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            BlockingQueue<String> roster =
                    subscribeRosterAndAwaitReady(owner);

            Future<Throwable> kickFuture =
                    executor.submit(
                            concurrentAttempt(
                                    ready,
                                    start,
                                    () -> moderationService.kick(
                                            roomId,
                                            ownerId,
                                            guestId
                                    )
                            )
                    );

            Future<Throwable> banFuture =
                    executor.submit(
                            concurrentAttempt(
                                    ready,
                                    start,
                                    () -> moderationService.ban(
                                            roomId,
                                            ownerId,
                                            guestId
                                    )
                            )
                    );

            assertThat(
                    ready.await(10, TimeUnit.SECONDS)
            ).isTrue();

            start.countDown();

            Throwable kickFailure =
                    kickFuture.get(20, TimeUnit.SECONDS);

            Throwable banFailure =
                    banFuture.get(20, TimeUnit.SECONDS);

            // 밴은 강퇴가 먼저 처리됐더라도 성공
            assertThat(banFailure).isNull();

            // 강퇴는 성공하거나 ROOM_NOT_JOINED
            assertMayHaveLostMembershipRace(kickFailure);

            // 실제 소속 삭제는 한 번이므로
            // Roster 변경 이벤트도 한 번만 전송
            assertOneRosterEvent(roster);

            assertThat(
                    banRepository.existsByRoom_IdAndMember_Id(
                            roomId,
                            guestId
                    )
            ).isTrue();

            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    guestId
                            )
            ).isFalse();

            // 방장은 정상적으로 연결 유지
            assertThat(owner.isConnected()).isTrue();

        } finally {
            start.countDown();
            executor.shutdownNow();
            close(owner);
        }
    }

    @Test
    void kickedMember_canJoinAndSubscribeAgain()
            throws Exception {

        // given: 일반 강퇴
        moderationService.kick(
                roomId,
                ownerId,
                guestId
        );

        assertThat(
                roomMemberRepository.existsByRoomIdAndMemberId(
                        roomId,
                        guestId
                )
        ).isFalse();

        // 밴 기록은 생성되지 않아야 함
        assertThat(
                banRepository.existsByRoom_IdAndMember_Id(
                        roomId,
                        guestId
                )
        ).isFalse();

        // when: 다시 정상 가입
        roomService.join(roomId, guestId);

        StompSession rejoined = connect(guestId);

        try {
            // 실제 /members 구독 및 MESSAGE 수신 확인
            subscribeRosterAndAwaitReady(rejoined);

            assertThat(rejoined.isConnected()).isTrue();

            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    guestId
                            )
            ).isTrue();

        } finally {
            close(rejoined);
        }
    }

    private void assertMembersSubscriptionDenied(
            UUID memberId,
            Long targetRoomId
    ) throws Exception {

        CountDownLatch denied = new CountDownLatch(1);

        AtomicBoolean receivedMessage =
                new AtomicBoolean(false);

        StompSessionHandlerAdapter handler =
                new StompSessionHandlerAdapter() {

                    @Override
                    public void handleFrame(
                            StompHeaders headers,
                            Object payload
                    ) {
                        // STOMP ERROR 프레임
                        denied.countDown();
                    }

                    @Override
                    public void handleTransportError(
                            StompSession session,
                            Throwable exception
                    ) {
                        // 권한 거부에 따른 연결 종료
                        // 또는 전송 계층 오류
                        denied.countDown();
                    }
                };

        StompSession session =
                connect(memberId, handler);

        try {
            session.subscribe(
                    "/topic/rooms/"
                            + targetRoomId
                            + "/members",
                    new StompFrameHandler() {

                        @Override
                        public Type getPayloadType(
                                StompHeaders headers
                        ) {
                            return byte[].class;
                        }

                        @Override
                        public void handleFrame(
                                StompHeaders headers,
                                Object payload
                        ) {
                            receivedMessage.set(true);
                        }
                    }
            );

            assertThat(
                    denied.await(10, TimeUnit.SECONDS)
            )
                    .as("권한 없는 SUBSCRIBE는 거부되어야 합니다.")
                    .isTrue();

            assertThat(receivedMessage.get())
                    .as("권한 없는 회원에게 MESSAGE가 전달되면 안 됩니다.")
                    .isFalse();

        } finally {
            close(session);
        }
    }

    @Test
    void bannedMember_newConnection_cannotSubscribeMembersTopic()
            throws Exception {

        // given: 회원 밴
        moderationService.ban(
                roomId,
                ownerId,
                guestId
        );

        assertThat(
                banRepository.existsByRoom_IdAndMember_Id(
                        roomId,
                        guestId
                )
        ).isTrue();

        assertThat(
                roomMemberRepository.existsByRoomIdAndMemberId(
                        roomId,
                        guestId
                )
        ).isFalse();

        // when & then:
        // 새 OAuth 세션으로 WebSocket에 연결해도
        // 밴된 방의 /members 구독은 거부
        assertMembersSubscriptionDenied(
                guestId,
                roomId
        );
    }

    @Test
    void clientCannotForgeRosterChangedBySendingToTopic()
            throws Exception {

        StompSession owner = connect(ownerId);

        CountDownLatch denied =
                new CountDownLatch(1);

        StompSessionHandlerAdapter attackerHandler =
                new StompSessionHandlerAdapter() {

                    @Override
                    public void handleFrame(
                            StompHeaders headers,
                            Object payload
                    ) {
                        denied.countDown();
                    }

                    @Override
                    public void handleTransportError(
                            StompSession session,
                            Throwable exception
                    ) {
                        denied.countDown();
                    }
                };

        StompSession attacker =
                connect(guestId, attackerHandler);

        try {
            // 방장은 정상적으로 Roster 토픽 구독
            BlockingQueue<String> roster =
                    subscribeRosterAndAwaitReady(owner);

            // when:
            // 클라이언트가 서버 이벤트를 위조해
            // /topic 경로로 직접 SEND
            attacker.send(
                    "/topic/rooms/" + roomId + "/members",
                    "{\"roomId\":" + roomId
                            + ",\"type\":\"ROSTER_CHANGED\"}"
            );

            // then: 서버가 SEND 거부
            assertThat(
                    denied.await(10, TimeUnit.SECONDS)
            )
                    .as("클라이언트의 /topic SEND는 거부되어야 합니다.")
                    .isTrue();

            // 정상 구독자에게 위조 이벤트 전달 금지
            assertThat(
                    roster.poll(
                            1,
                            TimeUnit.SECONDS
                    )
            )
                    .as("위조한 Roster 이벤트가 전파되면 안 됩니다.")
                    .isNull();

            // 방장은 계속 연결 유지
            assertThat(owner.isConnected()).isTrue();

        } finally {
            close(attacker);
            close(owner);
        }
    }

    @Test
    void memberCannotSubscribeToOtherRoomsMembersTopic()
            throws Exception {

        // given: 다른 방장 회원 생성
        UUID otherOwnerId =
                createMember(
                        "other-owner-" + UUID.randomUUID(),
                        "다른방장"
                ).getId();

        // 다른 스터디룸 생성
        Long otherRoomId = roomService.create(
                otherOwnerId,
                new StudyRoomCreateRequest(
                        "다른 스터디룸",
                        "STOMP 접근 권한 검증",
                        3
                )
        ).id();

        // guestId는 기존 roomId에만 가입된 상태
        assertThat(
                roomMemberRepository.existsByRoomIdAndMemberId(
                        roomId,
                        guestId
                )
        ).isTrue();

        assertThat(
                roomMemberRepository.existsByRoomIdAndMemberId(
                        otherRoomId,
                        guestId
                )
        ).isFalse();

        // when & then:
        // 다른 방의 /members 구독은 거부되어야 함
        assertMembersSubscriptionDenied(
                guestId,
                otherRoomId
        );
    }
}