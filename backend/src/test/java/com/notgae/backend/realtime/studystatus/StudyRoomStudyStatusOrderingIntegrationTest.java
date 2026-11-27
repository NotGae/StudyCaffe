package com.notgae.backend.realtime.studystatus;

import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.studystatus.event.RoomStudyStatusChangedEvent;
import com.notgae.backend.realtime.studystatus.event.RoomStudyStatusEventListener;
import com.notgae.backend.realtime.studystatus.service.RoomStudyStatusQueryService;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Ponytail Audit #20 — Real PostgreSQL + Spring WebSocket/STOMP AFTER_COMMIT
 * broadcast order inversion reproduction.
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
@Import(StudyRoomStudyStatusOrderingIntegrationTest.TestInfrastructure.class)
class StudyRoomStudyStatusOrderingIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("study_status_ordering_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestInfrastructure {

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
        public ResponseEntity<Void> issueTestSession(
                @PathVariable UUID memberId,
                HttpServletRequest request
        ) {
            var user = new CustomOAuth2User(
                    memberId,
                    Map.of("sub", "test-user"),
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            var auth = new UsernamePasswordAuthenticationToken(
                    user,
                    "N/A",
                    user.getAuthorities()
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

    @LocalServerPort
    int port;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomService roomService;

    @Autowired
    StudyRoomModerationService moderationService;

    @Autowired
    StudySessionService studySessionService;

    @Autowired
    StudySessionRepository studySessionRepository;

    @Autowired
    RoomStudyStatusQueryService queryService;

    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @MockitoSpyBean
    RoomStudyStatusEventListener eventListener;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    private UUID ownerId;
    private UUID guestId;
    private UUID observerId;
    private Long roomId;

    private ThreadPoolTaskScheduler clientScheduler;
    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        reset(eventListener);

        String suffix = UUID.randomUUID().toString();
        ownerId = memberRepository.saveAndFlush(Member.createOAuthMember(
                "ss-owner-" + suffix + "@test.local", "방장", null, OAuthProvider.GOOGLE, "ss-owner-" + suffix
        )).getId();
        guestId = memberRepository.saveAndFlush(Member.createOAuthMember(
                "ss-guest-" + suffix + "@test.local", "공부회원", null, OAuthProvider.GOOGLE, "ss-guest-" + suffix
        )).getId();
        observerId = memberRepository.saveAndFlush(Member.createOAuthMember(
                "ss-obs-" + suffix + "@test.local", "관찰자", null, OAuthProvider.GOOGLE, "ss-obs-" + suffix
        )).getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest("순서 역전 검증 방", "AFTER_COMMIT 경합", 5)
        ).id();
        roomService.join(roomId, guestId);
        roomService.join(roomId, observerId);

        clientScheduler = new ThreadPoolTaskScheduler();
        clientScheduler.setPoolSize(1);
        clientScheduler.setThreadNamePrefix("ss-stomp-test-");
        clientScheduler.initialize();

        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new CompositeMessageConverter(List.of(
                new StringMessageConverter(),
                new SimpleMessageConverter()
        )));
        stompClient.setTaskScheduler(clientScheduler);
    }

    @AfterEach
    void tearDown() {
        reset(eventListener);
        if (stompClient != null) {
            stompClient.stop();
        }
        if (clientScheduler != null) {
            clientScheduler.shutdown();
        }
    }

    private String testSessionCookie(UUID memberId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/__test/session/" + memberId)
                )
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        HttpResponse<Void> response = HttpClient.newHttpClient().send(
                withCsrf(request),
                HttpResponse.BodyHandlers.discarding()
        );
        assertThat(response.statusCode()).isEqualTo(204);
        return response.headers().allValues("set-cookie").stream()
                .map(v -> v.split(";", 2)[0])
                .filter(v -> v.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow();
    }

    private StompSession connect(String cookie) throws Exception {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add(HttpHeaders.COOKIE, cookie);
        headers.setOrigin("http://localhost:" + port);
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.setHeartbeat(new long[]{0, 0});
        return stompClient.connectAsync(
                "ws://localhost:" + port + "/ws",
                headers,
                connectHeaders,
                new StompSessionHandlerAdapter() {}
        ).get(10, TimeUnit.SECONDS);
    }

    private BlockingQueue<String> subscribeStudyStatusAndAwaitReady(StompSession session)
            throws InterruptedException {
        String destination = "/topic/rooms/" + roomId + "/study-status";
        String probe = "__ready__:" + UUID.randomUUID();
        CountDownLatch ready = new CountDownLatch(1);
        BlockingQueue<String> inbox = new LinkedBlockingQueue<>();

        session.subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                String msg = new String((byte[]) payload, StandardCharsets.UTF_8);
                if (probe.equals(msg)) {
                    ready.countDown();
                } else if (!msg.startsWith("__ready__:")) {
                    inbox.offer(msg);
                }
            }
        });

        for (int i = 0; i < 25; i++) {
            messagingTemplate.convertAndSend(destination, probe);
            if (ready.await(200, TimeUnit.MILLISECONDS)) {
                break;
            }
        }
        assertThat(ready.getCount()).as("STOMP study-status subscription ready").isZero();
        return inbox;
    }

    private HttpResponse<String> getStudyStatusRest(String cookie) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/api/study-rooms/" + roomId + "/study-status")
                )
                .header(HttpHeaders.COOKIE, cookie)
                .GET()
                .build();
        return HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void afterCommitDelay_invertsStompOrderAcrossTwoSubscribers_whileDbAndRestHaveLatestStudying()
            throws Exception {
        String ownerCookie = testSessionCookie(ownerId);
        String observerCookie = testSessionCookie(observerId);

        StompSession ownerSession = connect(ownerCookie);
        StompSession observerSession = connect(observerCookie);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            BlockingQueue<String> ownerInbox = subscribeStudyStatusAndAwaitReady(ownerSession);
            BlockingQueue<String> observerInbox = subscribeStudyStatusAndAwaitReady(observerSession);

            // 1. Start session (STUDYING)
            var started = studySessionService.start(roomId, guestId);
            assertThat(ownerInbox.poll(10, TimeUnit.SECONDS)).contains("\"status\":\"STUDYING\"");
            assertThat(observerInbox.poll(10, TimeUnit.SECONDS)).contains("\"status\":\"STUDYING\"");

            // 2. Intercept Tx A (PAUSED) AFTER_COMMIT callback with latches
            CountDownLatch txAEnteredAfterCommit = new CountDownLatch(1);
            CountDownLatch releaseTxABroadcast = new CountDownLatch(1);
            List<String> publishOrder = new CopyOnWriteArrayList<>();

            doAnswer(invocation -> {
                RoomStudyStatusChangedEvent event = invocation.getArgument(0);
                String status = event.member().status().name();
                if ("PAUSED".equals(status)) {
                    txAEnteredAfterCommit.countDown();
                    assertThat(releaseTxABroadcast.await(10, TimeUnit.SECONDS)).isTrue();
                }
                publishOrder.add(status);
                return invocation.callRealMethod();
            }).when(eventListener).onStatusChanged(any(RoomStudyStatusChangedEvent.class));

            // 3. Tx A commits PAUSED in PostgreSQL, then blocks inside AFTER_COMMIT before convertAndSend
            Future<?> txAFuture = executor.submit(() -> studySessionService.pause(started.id(), guestId));
            assertThat(txAEnteredAfterCommit.await(10, TimeUnit.SECONDS))
                    .as("Tx A must commit PAUSED and enter AFTER_COMMIT")
                    .isTrue();

            // Verify DB already committed PAUSED before Tx B starts
            assertThat(studySessionRepository.findById(started.id()).orElseThrow().getStatus())
                    .isEqualTo(StudySessionStatus.PAUSED);

            // 4. Tx B commits STUDYING in PostgreSQL and broadcasts immediately BEFORE Tx A
            studySessionService.resume(started.id(), guestId);

            // Both real STOMP subscribers receive Tx B's STUDYING first
            String ownerFirst = ownerInbox.poll(10, TimeUnit.SECONDS);
            String observerFirst = observerInbox.poll(10, TimeUnit.SECONDS);
            assertThat(ownerFirst).contains("\"status\":\"STUDYING\"");
            assertThat(observerFirst).contains("\"status\":\"STUDYING\"");

            // 5. Release Tx A -> late PAUSED broadcast arrives SECOND on both subscribers
            releaseTxABroadcast.countDown();
            txAFuture.get(10, TimeUnit.SECONDS);

            String ownerSecond = ownerInbox.poll(10, TimeUnit.SECONDS);
            String observerSecond = observerInbox.poll(10, TimeUnit.SECONDS);
            assertThat(ownerSecond).contains("\"status\":\"PAUSED\"");
            assertThat(observerSecond).contains("\"status\":\"PAUSED\"");

            // 6. Prove DB commit order (PAUSED -> STUDYING) vs STOMP publish/receive order (STUDYING -> PAUSED)
            assertThat(publishOrder).containsExactly("STUDYING", "PAUSED");

            // Final DB state & REST snapshot are STUDYING, while the last STOMP payload was stale PAUSED!
            assertThat(studySessionRepository.findById(started.id()).orElseThrow().getStatus())
                    .isEqualTo(StudySessionStatus.STUDYING);

            HttpResponse<String> restSnapshot = getStudyStatusRest(ownerCookie);
            assertThat(restSnapshot.statusCode()).isEqualTo(200);
            assertThat(restSnapshot.body())
                    .contains("\"memberId\":\"" + guestId + "\"")
                    .contains("\"status\":\"STUDYING\"");
        } finally {
            executor.shutdownNow();
            if (ownerSession.isConnected()) ownerSession.disconnect();
            if (observerSession.isConnected()) observerSession.disconnect();
        }
    }

    @Test
    void afterCommitDelay_finishThenNewSession_deliversStaleIdleAfterNewSessionStudying()
            throws Exception {
        String ownerCookie = testSessionCookie(ownerId);
        StompSession ownerSession = connect(ownerCookie);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            BlockingQueue<String> ownerInbox = subscribeStudyStatusAndAwaitReady(ownerSession);

            var firstSession = studySessionService.start(roomId, guestId);
            assertThat(ownerInbox.poll(10, TimeUnit.SECONDS))
                    .contains("\"sessionId\":" + firstSession.id())
                    .contains("\"status\":\"STUDYING\"");

            CountDownLatch finishEnteredAfterCommit = new CountDownLatch(1);
            CountDownLatch releaseFinishBroadcast = new CountDownLatch(1);

            doAnswer(invocation -> {
                RoomStudyStatusChangedEvent event = invocation.getArgument(0);
                if ("IDLE".equals(event.member().status().name())) {
                    finishEnteredAfterCommit.countDown();
                    assertThat(releaseFinishBroadcast.await(10, TimeUnit.SECONDS)).isTrue();
                }
                return invocation.callRealMethod();
            }).when(eventListener).onStatusChanged(any(RoomStudyStatusChangedEvent.class));

            // Tx A: finish firstSession (commits COMPLETED -> publishes IDLE)
            Future<?> finishFuture = executor.submit(() -> studySessionService.finish(firstSession.id(), guestId));
            assertThat(finishEnteredAfterCommit.await(10, TimeUnit.SECONDS)).isTrue();

            // Tx B: start brand-new session secondSession (commits STUDYING -> broadcasts first)
            var secondSession = studySessionService.start(roomId, guestId);
            assertThat(secondSession.id()).isNotEqualTo(firstSession.id());

            String firstReceived = ownerInbox.poll(10, TimeUnit.SECONDS);
            assertThat(firstReceived)
                    .contains("\"sessionId\":" + secondSession.id())
                    .contains("\"status\":\"STUDYING\"");

            // Release delayed finish broadcast -> stale IDLE arrives AFTER new session STUDYING
            releaseFinishBroadcast.countDown();
            finishFuture.get(10, TimeUnit.SECONDS);

            String secondReceived = ownerInbox.poll(10, TimeUnit.SECONDS);
            assertThat(secondReceived)
                    .contains("\"sessionId\":null")
                    .contains("\"status\":\"IDLE\"");

            // DB & REST snapshot reflect the new active session (STUDYING, secondSession.id)
            HttpResponse<String> restSnapshot = getStudyStatusRest(ownerCookie);
            assertThat(restSnapshot.statusCode()).isEqualTo(200);
            assertThat(restSnapshot.body())
                    .contains("\"sessionId\":" + secondSession.id())
                    .contains("\"status\":\"STUDYING\"");
        } finally {
            executor.shutdownNow();
            if (ownerSession.isConnected()) ownerSession.disconnect();
        }
    }

    @Test
    void revokedMembership_restSnapshotReturns403_preventingStaleStateReapplication()
            throws Exception {
        String observerCookie = testSessionCookie(observerId);

        assertThat(getStudyStatusRest(observerCookie).statusCode()).isEqualTo(200);

        moderationService.kick(roomId, ownerId, observerId);

        HttpResponse<String> afterKick = getStudyStatusRest(observerCookie);
        assertThat(afterKick.statusCode()).isEqualTo(403);
    }
}
