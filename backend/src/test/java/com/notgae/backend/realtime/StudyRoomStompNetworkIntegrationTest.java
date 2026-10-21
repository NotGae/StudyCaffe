
package com.notgae.backend.realtime;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.realtime.chat.service.StudyRoomChatService;
import com.notgae.backend.realtime.presence.service.StudyRoomPresenceRegistry;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.service.StudyRoomService;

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
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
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
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.realtime.chat.service.StudyRoomChatService;

import org.springframework.messaging.converter.CompositeMessageConverter;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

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
@Import(
        StudyRoomStompNetworkIntegrationTest.TestInfrastructure.class
)
class StudyRoomStompNetworkIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("studyroom_stomp_network_test")
                    .withUsername("test")
                    .withPassword("test");

    // =====================================
    // 테스트 전용 Spring 설정
    // =====================================

    @TestConfiguration(proxyBeanMethods = false)
    static class TestInfrastructure {

        @Bean
        @Primary
        CacheManager stompTestCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }

        @Bean
        TestSessionController testSessionController() {
            return new TestSessionController();
        }
    }

    /**
     * 테스트 전용 세션 발급 컨트롤러.
     * 실제 운영 코드에 추가하면 안 된다.
     */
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

            var auth =
                    new UsernamePasswordAuthenticationToken(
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

    // =====================================
    // 의존성 주입
    // =====================================

    @LocalServerPort
    int port;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomService roomService;

    @Autowired
    StudyRoomChatMessageRepository chatRepository;

    @Autowired
    StudyRoomChatService chatService;

    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    StudyRoomPresenceRegistry presenceRegistry;

    @Autowired
    StudySessionService studySessionService;

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;

    private WebSocketStompClient stompClient;
    private ThreadPoolTaskScheduler scheduler;

    // =====================================
    // 테스트 데이터 초기화
    // =====================================

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "ws-owner-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "ws-owner-" + suffix
                )
        );

        Member guest = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "ws-guest-" + suffix + "@test.local",
                        "회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "ws-guest-" + suffix
                )
        );

        ownerId = owner.getId();
        guestId = guest.getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "네트워크 STOMP 테스트",
                        "회원별 구독 검증",
                        3
                )
        ).id();

        roomService.join(roomId, guestId);

        scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("stomp-test-");
        scheduler.initialize();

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

        stompClient.setTaskScheduler(scheduler);
    }

    @AfterEach
    void tearDown() {

        if (stompClient != null) {
            stompClient.stop();
        }

        if (scheduler != null) {
            scheduler.shutdown();
        }
    }

    // =====================================
    // 테스트용 HTTP 세션 쿠키 발급
    // =====================================

    private String testSessionCookie(UUID memberId)
            throws Exception {

        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:" + port
                                        + "/__test/session/"
                                        + memberId
                        )
                )
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<Void> response =
                HttpClient.newHttpClient().send(
                        request,
                        HttpResponse.BodyHandlers.discarding()
                );

        assertThat(response.statusCode())
                .isEqualTo(204);

        return response.headers()
                .allValues("set-cookie")
                .stream()
                .map(value -> value.split(";", 2)[0])
                .filter(value ->
                        value.startsWith("JSESSIONID=")
                )
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "JSESSIONID cookie not issued"
                        )
                );
    }

    // =====================================
    // 실제 WebSocket/STOMP 연결
    // =====================================

    private StompSession connect(
            String cookie,
            StompSessionHandlerAdapter handler
    ) throws Exception {

        WebSocketHttpHeaders wsHeaders =
                new WebSocketHttpHeaders();

        wsHeaders.add(HttpHeaders.COOKIE, cookie);

        wsHeaders.setOrigin(
                "http://localhost:" + port
        );

        StompHeaders connectHeaders = new StompHeaders();

        connectHeaders.setHeartbeat(
                new long[]{0, 0}
        );

        return stompClient.connectAsync(
                "ws://localhost:" + port + "/ws",
                wsHeaders,
                connectHeaders,
                handler
        ).get(10, TimeUnit.SECONDS);
    }

    // =====================================
    // 채팅 메시지 핸들러
    // =====================================

    private static StompFrameHandler ignoreChatMessages() {

        return new StompFrameHandler() {

            @Override
            public Type getPayloadType(
                    StompHeaders headers
            ) {
                return String.class;
            }

            @Override
            public void handleFrame(
                    StompHeaders headers,
                    Object payload
            ) {
                // 아직 채팅 기능이 없으므로 수신 메시지 무시
            }
        };
    }

    // =====================================
    // 1. 인증된 회원 연결 및 구독 성공
    // =====================================

    @Test
    void loggedInMember_connectsAndSubscribesToOwnRoom()
            throws Exception {

        // given
        StompSession session = connect(
                testSessionCookie(guestId),
                new StompSessionHandlerAdapter() {}
        );

        try {
            // 1. STOMP 연결 성공
            assertThat(session.isConnected()).isTrue();

            // 2. 자기 방을 구독하고 실제 MESSAGE 수신
            assertCanReceiveRoomMessage(
                    session,
                    roomId
            );

            // 3. 메시지 수신 후에도 연결 유지
            assertThat(session.isConnected()).isTrue();

        } finally {

            if (session.isConnected()) {
                session.disconnect();
            }
        }
    }

    // =====================================
    // 2. 비로그인 WebSocket 연결 거부
    // =====================================

    @Test
    void unauthenticatedHandshake_isRejected() {

        assertThatThrownBy(
                () -> stompClient.connectAsync(
                        "ws://localhost:" + port + "/ws",
                        new StompSessionHandlerAdapter() {}
                ).get(10, TimeUnit.SECONDS)
        ).isInstanceOf(ExecutionException.class);
    }

    // =====================================
    // 3. 다른 방 구독 거부
    // =====================================

    @Test
    void subscriptionToOtherRoom_isRejected() throws Exception {

        // 다른 회원이 소유한 활성 스터디룸 생성
        String suffix = UUID.randomUUID().toString();

        Member anotherOwner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "other-owner-" + suffix + "@test.local",
                        "다른방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "other-owner-" + suffix
                )
        );

        Long otherRoomId = roomService.create(
                anotherOwner.getId(),
                new StudyRoomCreateRequest(
                        "다른 방",
                        "접근 금지",
                        3
                )
        ).id();


        CountDownLatch denied = new CountDownLatch(1);

        StompSessionHandlerAdapter handler =
                new StompSessionHandlerAdapter() {

                    @Override
                    public void handleFrame(
                            StompHeaders headers,
                            Object payload
                    ) {
                        // 서버에서 STOMP ERROR 프레임 수신
                        denied.countDown();
                    }

                    @Override
                    public void handleTransportError(
                            StompSession session,
                            Throwable exception
                    ) {
                        // WebSocket 연결이 오류로 종료되는 경우
                        denied.countDown();
                    }
                };

        StompSession session = connect(
                testSessionCookie(guestId),
                handler
        );

        try {

            // 현재 회원이 가입하지 않은 방 구독
            session.subscribe(
                    "/topic/rooms/" + otherRoomId + "/chat",
                    ignoreChatMessages()
            );

            assertThat(
                    denied.await(10, TimeUnit.SECONDS)
            )
                    .as(
                            "Unauthorized SUBSCRIBE must result in ERROR or a connection failure"
                    )
                    .isTrue();

        } finally {

            if (session.isConnected()) {
                session.disconnect();
            }
        }
    }

    // =====================================
    // 4. 방 탈퇴 시 기존 STOMP 연결 종료
    // =====================================

    @Test
    void leaveRoom_disconnectsExistingStompConnection()
            throws Exception {

        // given
        StompSession session = connect(
                testSessionCookie(guestId),
                new StompSessionHandlerAdapter() {}
        );

        try {
            // 1. STOMP 연결 확인
            assertThat(session.isConnected()).isTrue();

            // 2. 실제 방 구독 및 메시지 수신 검증
            assertCanReceiveRoomMessage(
                    session,
                    roomId
            );

            assertThat(session.isConnected()).isTrue();

            // 3. 스터디룸 탈퇴
            // DB COMMIT
            // -> AFTER_COMMIT 이벤트
            // -> WebSocketSessionRegistry.closeAllForMember()
            roomService.leave(roomId, guestId);

            // 4. 서버에서 연결 종료할 때까지 대기
            long deadline =
                    System.nanoTime()
                            + Duration.ofSeconds(10).toNanos();

            while (session.isConnected()
                    && System.nanoTime() < deadline) {

                Thread.sleep(50);
            }

            // 5. 연결 종료 검증
            assertThat(session.isConnected())
                    .as("방 탈퇴 이후 STOMP 연결이 종료되어야 합니다")
                    .isFalse();

        } finally {

            if (session.isConnected()) {
                session.disconnect();
            }
        }
    }

    private void assertCanReceiveRoomMessage(
            StompSession session,
            Long targetRoomId
    ) throws InterruptedException {

        String destination =
                "/topic/rooms/" + targetRoomId + "/chat";

        // 다른 테스트 메시지와 구분할 고유 값
        String expectedMessage =
                "test-probe-" + UUID.randomUUID();

        CountDownLatch received = new CountDownLatch(1);

        // 1. 클라이언트가 실제 방 채팅을 구독
        session.subscribe(
                destination,
                new StompFrameHandler() {

                    @Override
                    public Type getPayloadType(
                            StompHeaders headers
                    ) {
                        return String.class;
                    }

                    @Override
                    public void handleFrame(
                            StompHeaders headers,
                            Object payload
                    ) {
                        if (expectedMessage.equals(payload)) {
                            received.countDown();
                        }
                    }
                }
        );

        // 2. SUBSCRIBE는 비동기적으로 처리되므로
        // 구독 등록이 완료될 때까지 테스트 메시지 재전송
        for (int attempt = 0; attempt < 20; attempt++) {

            messagingTemplate.convertAndSend(
                    destination,
                    expectedMessage
            );

            if (received.await(250, TimeUnit.MILLISECONDS)) {
                break;
            }
        }

        // 3. 실제 STOMP MESSAGE 수신 검증
        assertThat(received.getCount())
                .as("가입한 방의 STOMP MESSAGE를 수신해야 합니다")
                .isZero();
    }

    @Test
    void twoMembers_sendReceiveAndPersistChat()
            throws Exception {

        // given - 두 회원의 실제 STOMP 연결
        StompSession ownerSession = connect(
                testSessionCookie(ownerId),
                new StompSessionHandlerAdapter() {}
        );

        StompSession guestSession = connect(
                testSessionCookie(guestId),
                new StompSessionHandlerAdapter() {}
        );

        try {
            assertThat(ownerSession.isConnected()).isTrue();
            assertThat(guestSession.isConnected()).isTrue();

            // 두 회원 모두 같은 방의 채팅을 구독
            BlockingQueue<String> ownerInbox =
                    subscribeChatAndAwaitReady(
                            ownerSession,
                            roomId
                    );

            BlockingQueue<String> guestInbox =
                    subscribeChatAndAwaitReady(
                            guestSession,
                            roomId
                    );

            String content =
                    "hello-chat-" + UUID.randomUUID();

            // when - 회원 B가 채팅 전송
            sendChat(
                    guestSession,
                    roomId,
                    "  " + content + "  "
            );

            // then - 두 회원 모두 MESSAGE 수신
            String ownerReceived =
                    ownerInbox.poll(10, TimeUnit.SECONDS);

            String guestReceived =
                    guestInbox.poll(10, TimeUnit.SECONDS);

            assertThat(ownerReceived)
                    .as("방장이 채팅을 수신해야 합니다")
                    .isNotNull();

            assertThat(guestReceived)
                    .as("메시지 작성자도 채팅을 수신해야 합니다")
                    .isNotNull();

            // 메시지 내용 확인
            assertThat(ownerReceived).contains(content);
            assertThat(guestReceived).contains(content);

            // 발신 회원 및 방 ID 확인
            assertThat(ownerReceived)
                    .contains(guestId.toString());

            assertThat(ownerReceived)
                    .contains("\"roomId\":" + roomId);

            // 두 클라이언트가 같은 JSON 응답 수신
            assertThat(ownerReceived)
                    .isEqualTo(guestReceived);

            // PostgreSQL 실제 저장 결과 확인
            List<StudyRoomChatMessage> savedMessages =
                    chatRepository
                            .findTop50ByRoomIdOrderByIdDesc(roomId);

            assertThat(savedMessages).hasSize(1);

            StudyRoomChatMessage saved =
                    savedMessages.get(0);

            assertThat(saved.getId()).isNotNull();
            assertThat(saved.getContent())
                    .isEqualTo(content);

            assertThat(saved.getSender().getId())
                    .isEqualTo(guestId);

            assertThat(saved.getRoom().getId())
                    .isEqualTo(roomId);

            assertThat(saved.getCreatedAt())
                    .isNotNull();

        } finally {

            if (ownerSession.isConnected()) {
                ownerSession.disconnect();
            }

            if (guestSession.isConnected()) {
                guestSession.disconnect();
            }
        }
    }

    @Test
    void chatRollback_doesNotPersistOrBroadcast()
            throws Exception {

        StompSession ownerSession = connect(
                testSessionCookie(ownerId),
                new StompSessionHandlerAdapter() {}
        );

        try {
            BlockingQueue<String> ownerInbox =
                    subscribeChatAndAwaitReady(
                            ownerSession,
                            roomId
                    );

            String content =
                    "rollback-chat-" + UUID.randomUUID();

            // when - 트랜잭션 안에서 채팅 저장 시도
            transactionTemplate.executeWithoutResult(tx -> {

                chatService.send(
                        roomId,
                        guestId,
                        content
                );

                // 실제 DB COMMIT 이전에 롤백
                tx.setRollbackOnly();
            });

            // then - DB에 메시지가 없어야 한다
            List<StudyRoomChatMessage> messages =
                    chatRepository
                            .findTop50ByRoomIdOrderByIdDesc(roomId);

            assertThat(messages).isEmpty();

            // 커밋 후 이벤트는 실행되지 않아야 한다
            String received =
                    ownerInbox.poll(
                            1,
                            TimeUnit.SECONDS
                    );

            assertThat(received)
                    .as("롤백된 채팅은 브로드캐스트되면 안 됩니다")
                    .isNull();

        } finally {

            if (ownerSession.isConnected()) {
                ownerSession.disconnect();
            }
        }
    }

    @Test
    void leaveRoom_preventsFurtherChatPersistence() {

        // given - 회원 B는 현재 방에 가입된 상태

        // when - 회원 B가 탈퇴
        roomService.leave(roomId, guestId);

        // then - 더 이상 채팅 저장 불가
        assertThatThrownBy(() ->
                chatService.send(
                        roomId,
                        guestId,
                        "after-leave-chat"
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_NOT_JOINED)
        );

        assertThat(
                chatRepository.findTop50ByRoomIdOrderByIdDesc(
                        roomId
                )
        ).isEmpty();
    }

    @Test
    void presence_multipleTabsAndDisconnects()
            throws Exception {

        String presenceDestination =
                "/topic/rooms/" + roomId + "/presence";

        // 회원 A의 첫 번째 탭
        StompSession ownerTab1 = connect(
                testSessionCookie(ownerId),
                new StompSessionHandlerAdapter() {}
        );

        // 회원 A의 두 번째 탭
        StompSession ownerTab2 = connect(
                testSessionCookie(ownerId),
                new StompSessionHandlerAdapter() {}
        );

        // 회원 B의 탭
        StompSession guestTab = connect(
                testSessionCookie(guestId),
                new StompSessionHandlerAdapter() {}
        );

        try {

            // 1. 회원 A의 첫 번째 탭에서 구독
            ownerTab1.subscribe(
                    presenceDestination,
                    ignorePresenceMessages()
            );

            awaitOnlineCount(1);

            assertThat(
                    presenceRegistry.snapshot(roomId)
                            .onlineMemberIds()
            ).containsExactly(ownerId);

            // 2. 회원 A의 두 번째 탭에서 구독
            ownerTab2.subscribe(
                    presenceDestination,
                    ignorePresenceMessages()
            );

            // 두 번째 구독이 실제로 등록되었는지 확인
            awaitSubscriptionCount(ownerId, 2);

            // 3. 회원 B 접속
            guestTab.subscribe(
                    presenceDestination,
                    ignorePresenceMessages()
            );

            awaitOnlineCount(2);

            assertThat(
                    presenceRegistry.snapshot(roomId)
                            .onlineMemberIds()
            ).containsExactlyInAnyOrder(
                    ownerId,
                    guestId
            );

            // 4. 회원 A의 첫 번째 탭 종료
            ownerTab1.disconnect();

            // 회원 A는 두 번째 탭이 남았으므로 온라인 유지
            awaitSubscriptionCount(ownerId, 1);
            awaitOnlineCount(2);

            // 5. 회원 B 종료
            guestTab.disconnect();

            awaitOnlineCount(1);

            assertThat(
                    presenceRegistry.snapshot(roomId)
                            .onlineMemberIds()
            ).containsExactly(ownerId);

            // 6. 회원 A의 마지막 탭 종료
            ownerTab2.disconnect();

            awaitOnlineCount(0);

            assertThat(
                    presenceRegistry.snapshot(roomId)
                            .onlineMemberIds()
            ).isEmpty();

        } finally {

            if (ownerTab1.isConnected()) {
                ownerTab1.disconnect();
            }

            if (ownerTab2.isConnected()) {
                ownerTab2.disconnect();
            }

            if (guestTab.isConnected()) {
                guestTab.disconnect();
            }
        }
    }

    @Test
    void studyStatus_startPauseResumeFinish_broadcastsChanges()
            throws Exception {

        // given: 방장의 WebSocket 연결
        StompSession ownerSession = connect(
                testSessionCookie(ownerId),
                new StompSessionHandlerAdapter() {}
        );

        try {
            BlockingQueue<String> inbox =
                    subscribeStudyStatusAndAwaitReady(
                            ownerSession,
                            roomId
                    );

            // 1. 다른 회원이 공부 시작
            var started = studySessionService.start(
                    roomId,
                    guestId
            );

            Long sessionId = started.id();

            String startEvent =
                    inbox.poll(10, TimeUnit.SECONDS);

            assertThat(startEvent).isNotNull();
            assertThat(startEvent)
                    .contains("\"status\":\"STUDYING\"");
            assertThat(startEvent)
                    .contains(guestId.toString());
            assertThat(startEvent)
                    .contains("\"roomId\":" + roomId);

            // 2. 일시정지
            studySessionService.pause(
                    sessionId,
                    guestId
            );

            String pauseEvent =
                    inbox.poll(10, TimeUnit.SECONDS);

            assertThat(pauseEvent).isNotNull();
            assertThat(pauseEvent)
                    .contains("\"status\":\"PAUSED\"");

            // 3. 재개
            studySessionService.resume(
                    sessionId,
                    guestId
            );

            String resumeEvent =
                    inbox.poll(10, TimeUnit.SECONDS);

            assertThat(resumeEvent).isNotNull();
            assertThat(resumeEvent)
                    .contains("\"status\":\"STUDYING\"");

            // 4. 종료
            studySessionService.finish(
                    sessionId,
                    guestId
            );

            String finishEvent =
                    inbox.poll(10, TimeUnit.SECONDS);

            assertThat(finishEvent).isNotNull();
            assertThat(finishEvent)
                    .contains("\"status\":\"IDLE\"");

            // 총 네 번의 상태 변경만 수신
            assertThat(inbox.poll(
                    300, TimeUnit.MILLISECONDS
            )).isNull();

        } finally {

            if (ownerSession.isConnected()) {
                ownerSession.disconnect();
            }
        }
    }

    @Test
    void studyStatus_rollbackDoesNotBroadcast()
            throws Exception {

        StompSession ownerSession = connect(
                testSessionCookie(ownerId),
                new StompSessionHandlerAdapter() {}
        );

        try {

            BlockingQueue<String> inbox =
                    subscribeStudyStatusAndAwaitReady(
                            ownerSession,
                            roomId
                    );

            // 트랜잭션 안에서 공부 시작 후 롤백
            transactionTemplate.executeWithoutResult(tx -> {

                studySessionService.start(
                        roomId,
                        guestId
                );

                tx.setRollbackOnly();
            });

            // 이벤트가 발행되지 않아야 함
            assertThat(
                    inbox.poll(1, TimeUnit.SECONDS)
            ).isNull();

        } finally {

            if (ownerSession.isConnected()) {
                ownerSession.disconnect();
            }
        }
    }

    @Test
    void studyStatus_restSnapshot_returnsRoomMembers()
            throws Exception {

        // given - 일반 회원이 공부 시작
        studySessionService.start(
                roomId,
                guestId
        );

        String cookie = testSessionCookie(ownerId);

        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:" + port
                                        + "/api/study-rooms/"
                                        + roomId
                                        + "/study-status"
                        )
                )
                .header(HttpHeaders.COOKIE, cookie)
                .GET()
                .build();

        // when
        HttpResponse<String> response =
                HttpClient.newHttpClient().send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        // then
        assertThat(response.statusCode()).isEqualTo(200);

        String body = response.body();

        assertThat(body)
                .contains("\"roomId\":" + roomId)
                .contains(ownerId.toString())
                .contains(guestId.toString())
                .contains("\"status\":\"STUDYING\"")
                .contains("\"status\":\"IDLE\"")
                .contains("\"serverTime\"");
    }

    private BlockingQueue<String> subscribeChatAndAwaitReady(
            StompSession session,
            Long targetRoomId
    ) throws InterruptedException {

        String destination =
                "/topic/rooms/" + targetRoomId + "/chat";

        String probe =
                "__ready_probe__:" + UUID.randomUUID();

        CountDownLatch ready = new CountDownLatch(1);

        BlockingQueue<String> inbox =
                new LinkedBlockingQueue<>();

        // 실제 STOMP 채팅 구독
        session.subscribe(
                destination,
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
                        String text = new String(
                                (byte[]) payload,
                                StandardCharsets.UTF_8
                        );

                        // 테스트 준비 확인용 메시지
                        if (text.startsWith("__ready_probe__:")) {
                            if (text.equals(probe)) {
                                ready.countDown();
                            }
                            return;
                        }

                        // 실제 채팅 MESSAGE 저장
                        inbox.offer(text);
                    }
                }
        );

        // 비동기 구독 등록 완료 확인
        for (int attempt = 0; attempt < 25; attempt++) {

            messagingTemplate.convertAndSend(
                    destination,
                    probe
            );

            if (ready.await(200, TimeUnit.MILLISECONDS)) {
                break;
            }
        }

        assertThat(ready.getCount())
                .as("STOMP 구독 등록이 완료되어야 합니다")
                .isZero();

        return inbox;
    }

    private void sendChat(
            StompSession session,
            Long targetRoomId,
            String content
    ) {
        StompHeaders headers = new StompHeaders();

        headers.setDestination(
                "/app/rooms/" + targetRoomId + "/chat.send"
        );

        headers.setContentType(MediaType.APPLICATION_JSON);

        // 테스트에서는 특수문자 없는 content를 사용한다.
        String json = """
            {"content":"%s"}
            """.formatted(content);

        session.send(
                headers,
                json.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static StompFrameHandler ignorePresenceMessages() {

        return new StompFrameHandler() {

            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(
                    StompHeaders headers,
                    Object payload
            ) {
                // 메시지 수신 자체는 허용하되
                // 이 테스트는 서버 Registry의 상태를 검증한다.
            }
        };
    }

    private void awaitOnlineCount(int expected)
            throws InterruptedException {

        long deadline =
                System.nanoTime()
                        + Duration.ofSeconds(10).toNanos();

        while (System.nanoTime() < deadline) {

            int actual =
                    presenceRegistry
                            .snapshot(roomId)
                            .onlineCount();

            if (actual == expected) {
                return;
            }

            Thread.sleep(50);
        }

        assertThat(
                presenceRegistry.snapshot(roomId).onlineCount()
        )
                .as("Presence 온라인 회원 수")
                .isEqualTo(expected);
    }

    private void awaitSubscriptionCount(
            UUID memberId,
            int expected
    ) throws InterruptedException {

        long deadline = System.nanoTime()
                + Duration.ofSeconds(10).toNanos();

        while (System.nanoTime() < deadline) {

            int actual = presenceRegistry.activeSubscriptionCount(
                    roomId, memberId
            );

            if (actual == expected) {
                return;
            }

            Thread.sleep(50);
        }

        assertThat(
                presenceRegistry.activeSubscriptionCount(
                        roomId, memberId
                )
        ).isEqualTo(expected);
    }

    private BlockingQueue<String> subscribeStudyStatusAndAwaitReady(
            StompSession session,
            Long targetRoomId
    ) throws InterruptedException {

        String destination =
                "/topic/rooms/" + targetRoomId + "/study-status";

        String probe =
                "__study_ready__:" + UUID.randomUUID();

        CountDownLatch ready = new CountDownLatch(1);

        BlockingQueue<String> inbox =
                new LinkedBlockingQueue<>();

        session.subscribe(
                destination,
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

                        String text = new String(
                                (byte[]) payload,
                                StandardCharsets.UTF_8
                        );

                        if (text.equals(probe)) {
                            ready.countDown();
                            return;
                        }

                        if (!text.startsWith("__study_ready__:")) {
                            inbox.offer(text);
                        }
                    }
                }
        );

        // 구독 등록 확인용 메시지
        for (int i = 0; i < 25; i++) {

            messagingTemplate.convertAndSend(
                    destination,
                    probe
            );

            if (ready.await(200, TimeUnit.MILLISECONDS)) {
                break;
            }
        }

        assertThat(ready.getCount())
                .as("공부 상태 STOMP 구독이 등록되어야 합니다")
                .isZero();

        return inbox;
    }
}