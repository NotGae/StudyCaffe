package com.notgae.backend.realtime;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.realtime.session.WebSocketSessionRegistry;
import com.notgae.backend.realtime.session.HttpSessionWebSocketState;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.service.StudyRoomService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.Filter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.ArgumentMatchers.any;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-google-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
        "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
        "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret",
        "server.tomcat.background-processor-delay=1s"
})
@Import(HttpSessionWebSocketRevocationIntegrationTest.Infrastructure.class)
class HttpSessionWebSocketRevocationIntegrationTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry properties) {
        properties.add("spring.data.redis.host", redis::getHost);
        properties.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Infrastructure {
        @Bean SessionController revocationSessionController() { return new SessionController(); }
        @Bean @org.springframework.core.annotation.Order(0)
        org.springframework.security.web.SecurityFilterChain revocationTestEndpoints(
                org.springframework.security.config.annotation.web.builders.HttpSecurity http) throws Exception {
            return http
                    .securityMatcher("/__revocation/**")
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .build();
        }
        @Bean HandshakeGate handshakeGate() { return new HandshakeGate(); }
        @Bean FilterRegistrationBean<Filter> handshakeGateFilter(HandshakeGate gate) {
            var filter = new FilterRegistrationBean<Filter>((request, response, chain) -> {
                Gate pause = gate.next.getAndSet(null);
                if (pause != null) {
                    pause.authenticated = ((HttpServletRequest) request).getUserPrincipal() != null;
                    pause.entered.countDown();
                    try {
                        if (!pause.release.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("gate timeout");
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(ex);
                    }
                }
                chain.doFilter(request, response);
            });
            filter.addUrlPatterns("/ws");
            filter.setOrder(Integer.MAX_VALUE); // after Spring Security, before the actual upgrade
            return filter;
        }
    }

    static class HandshakeGate { final AtomicReference<Gate> next = new AtomicReference<>(); }
    static class Gate {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        volatile boolean authenticated;
    }

    // Only installed in this test context. Real container sessions, no external OAuth calls.
    @RestController
    static class SessionController {
        volatile jakarta.servlet.http.HttpSession expiringSession;
        @PostMapping("/__revocation/session/{id}")
        ResponseEntity<Void> login(@PathVariable UUID id, HttpServletRequest request) {
            var user = new CustomOAuth2User(id, Map.of("sub", "synthetic"),
                    List.of(new SimpleGrantedAuthority("ROLE_USER")));
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new UsernamePasswordAuthenticationToken(user, "N/A", user.getAuthorities()));
            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
            return ResponseEntity.noContent().build();
        }

        @PostMapping("/__revocation/expire-soon")
        ResponseEntity<Void> expireSoon(HttpServletRequest request) {
            expiringSession = request.getSession(false);
            expiringSession.setMaxInactiveInterval(2);
            return ResponseEntity.noContent().build();
        }

        @PostMapping("/__revocation/invalidate")
        ResponseEntity<Void> invalidate(HttpServletRequest request) {
            request.getSession(false).invalidate();
            return ResponseEntity.noContent().build();
        }
    }

    @LocalServerPort int port;
    @Autowired MemberRepository members;
    @Autowired StudyRoomService rooms;
    @Autowired StudyRoomChatMessageRepository chats;
    @Autowired SimpMessagingTemplate broker;
    @Autowired HandshakeGate handshakeGate;
    @Autowired SessionController sessionController;
    @MockitoSpyBean WebSocketSessionRegistry sessionRegistry;
    private final HttpClient http = HttpClient.newHttpClient();
    private WebSocketStompClient client;
    private UUID memberId;
    private long roomId;
    private final List<StompSession> connections = new CopyOnWriteArrayList<>();
    private final List<String> cookies = new ArrayList<>();

    @BeforeEach void setUp() {
        String suffix = UUID.randomUUID().toString();
        Member member = members.saveAndFlush(Member.createOAuthMember(suffix + "@example.invalid",
                "synthetic", null, OAuthProvider.GOOGLE, suffix));
        memberId = member.getId();
        roomId = rooms.create(memberId, new StudyRoomCreateRequest("session test", "synthetic", 5)).id();
        client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new StringMessageConverter());
        client.setDefaultHeartbeat(new long[]{0, 0});
    }

    @AfterEach void tearDown() throws Exception {
        try {
            // Real HTTP logout also cleans up surviving other-device fixtures.
            for (String cookie : cookies) post("/api/logout", cookie);
        } finally {
            if (client != null) client.stop();
            connections.clear();
            cookies.clear();
        }
    }

    HttpResponse<Void> post(String path, String cookie) throws Exception {
        var csrf = bootstrap(cookie);
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(15)).POST(HttpRequest.BodyPublishers.noBody())
                .header(HttpHeaders.COOKIE, csrf.cookies())
                .header("X-XSRF-TOKEN", csrf.token());
        return http.send(request.build(), HttpResponse.BodyHandlers.discarding());
    }

    private int meStatus(String cookie) throws Exception {

        var request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/api/me")
                )
                .timeout(Duration.ofSeconds(15))
                .header(HttpHeaders.COOKIE, cookie)
                .GET()
                .build();

        return http.send(
                request,
                HttpResponse.BodyHandlers.discarding()
        ).statusCode();
    }

    record CsrfCookies(String cookies, String token) {}

    CsrfCookies bootstrap(String sessionCookie) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/csrf"))
                .timeout(Duration.ofSeconds(15)).GET();
        if (sessionCookie != null) request.header(HttpHeaders.COOKIE, sessionCookie);
        var response = http.send(request.build(), HttpResponse.BodyHandlers.discarding());
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(response.headers().firstValue("cache-control")).hasValue("no-store");
        String csrfCookie = response.headers().allValues("set-cookie").stream()
                .map(v -> v.split(";", 2)[0]).filter(v -> v.startsWith("XSRF-TOKEN="))
                .findFirst().orElseThrow();
        String token = java.net.URLDecoder.decode(csrfCookie.substring("XSRF-TOKEN=".length()),
                java.nio.charset.StandardCharsets.UTF_8);
        assertThat(token).isNotBlank();
        return new CsrfCookies(sessionCookie == null ? csrfCookie : sessionCookie + "; " + csrfCookie, token);
    }

    HttpResponse<String> rawMutation(String method, String path, String cookie, String token, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(15)).header(HttpHeaders.COOKIE, cookie)
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (token != null) request.header("X-XSRF-TOKEN", token);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    String login() throws Exception {
        var response = post("/__revocation/session/" + memberId, null);
        assertThat(response.statusCode()).isEqualTo(204);
        String cookie = response.headers().allValues("set-cookie").stream().map(v -> v.split(";", 2)[0])
                .filter(v -> v.startsWith("JSESSIONID=")).findFirst().orElseThrow();
        cookies.add(cookie);
        return cookie;
    }

    StompSession connect(String cookie) throws Exception {
        var headers = new WebSocketHttpHeaders();
        headers.add(HttpHeaders.COOKIE, cookie);
        headers.setOrigin("http://localhost:" + port);
        var session = client.connectAsync("ws://localhost:" + port + "/ws", headers,
                new StompSessionHandlerAdapter() {}).get(15, TimeUnit.SECONDS);
        connections.add(session);
        return session;
    }

    BlockingQueue<String> subscribe(StompSession session) throws Exception {
        var inbox = new LinkedBlockingQueue<String>();
        String destination = "/topic/rooms/" + roomId + "/chat";
        session.subscribe(destination, new StompFrameHandler() {
            public Type getPayloadType(StompHeaders headers) { return String.class; }
            public void handleFrame(StompHeaders headers, Object payload) { inbox.add((String) payload); }
        });
        String marker = "probe-" + UUID.randomUUID();
        await().atMost(Duration.ofSeconds(10)).until(() -> {
            broker.convertAndSend(destination, marker);
            return marker.equals(inbox.poll(200, TimeUnit.MILLISECONDS));
        });
        inbox.clear();
        return inbox;
    }

    void assertClosed(StompSession session) {
        await().atMost(Duration.ofSeconds(12)).untilAsserted(() -> assertThat(session.isConnected()).isFalse());
    }

    @Test void realHttpCsrfRejectionHasNoDatabaseOrLogoutSideEffects() throws Exception {
        String cookie = login();
        var socket = connect(cookie);
        var csrf = bootstrap(cookie); // fresh token after the test-only login
        String path = "/api/study-rooms/" + roomId;
        String body = "{\"name\":\"csrf updated\",\"description\":\"synthetic\"}";
        String originalName = rooms.findById(roomId).name();
        var missing = rawMutation("PATCH", path, cookie, null, body);
        var mismatch = rawMutation("PATCH", path, csrf.cookies(), "fixture-mismatch", body);
        for (var rejected : List.of(missing, mismatch)) {
            assertThat(rejected.statusCode()).isEqualTo(403);
            assertThat(rejected.body()).contains("CSRF_INVALID").doesNotContain(csrf.token(), "fixture-mismatch");
        }
        assertThat(rooms.findById(roomId).name()).isEqualTo(originalName);
        assertThat(rawMutation("PATCH", path, csrf.cookies(), csrf.token(), body).statusCode()).isEqualTo(200);
        assertThat(rooms.findById(roomId).name()).isEqualTo("csrf updated");

        assertThat(rawMutation("POST", "/api/logout", cookie, null, "").statusCode()).isEqualTo(403);
        assertThat(rawMutation("POST", "/api/logout", csrf.cookies(), "fixture-mismatch", "").statusCode()).isEqualTo(403);
        assertThat(socket.isConnected()).isTrue();
        subscribe(socket); // still authorized and receiving after rejected logout
        assertThat(post("/api/logout", cookie).statusCode()).isEqualTo(204);
        assertClosed(socket);
    }


    @ParameterizedTest
    @ValueSource(strings = {
            "different-site",
            "different-port",
            "different-scheme",
            "opaque-origin"
    })
    void realHandshakeRejectsOtherOriginsWithoutRegistering(
            String kind
    ) throws Exception {

        String cookie = login();

        String origin = switch (kind) {
            case "different-site" ->
                    "https://external.example.invalid";

            case "different-port" ->
                    "http://localhost:" +
                            (port == 65535 ? port - 1 : port + 1);

            case "different-scheme" ->
                    "https://localhost:" + port;

            case "opaque-origin" -> "null";

            default -> throw new IllegalArgumentException(kind);
        };

        clearInvocations(sessionRegistry);

        try {
            var socket = http.newWebSocketBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .header(HttpHeaders.COOKIE, cookie)
                    .header(HttpHeaders.ORIGIN, origin)
                    .buildAsync(
                            URI.create("ws://localhost:" + port + "/ws"),
                            new java.net.http.WebSocket.Listener() {}
                    )
                    .get(20, TimeUnit.SECONDS);

            socket.abort();
            fail("Cross-origin upgrade unexpectedly succeeded");

        } catch (ExecutionException rejected) {
            assertThat(rejected.getCause())
                    .isInstanceOf(WebSocketHandshakeException.class);

            var handshake =
                    (WebSocketHandshakeException) rejected.getCause();

            assertThat(handshake.getResponse().statusCode())
                    .isEqualTo(403);
        }

        verify(sessionRegistry, never()).register(any());

        // 정상 Origin에서는 기존 연결이 계속 가능해야 한다.
        assertThat(connect(cookie).isConnected()).isTrue();

        verify(sessionRegistry, timeout(2000).times(1))
                .register(any());
    }


    @Test void logoutClosesConnectionAndPreventsReceiveAndChatWrite() throws Exception {
        String cookie = login();
        var socket = connect(cookie);
        var inbox = subscribe(socket);

        assertThat(meStatus(cookie)).isEqualTo(200);

        assertThat(post("/api/logout", cookie).statusCode()).isEqualTo(204);
        assertClosed(socket);

        assertThat(meStatus(cookie)).isEqualTo(401);

        String marker = "after-logout-" + UUID.randomUUID();
        broker.convertAndSend("/topic/rooms/" + roomId + "/chat", marker);
        assertThat(inbox.poll(400, TimeUnit.MILLISECONDS)).isNull();
        assertThatThrownBy(() -> socket.send("/app/rooms/" + roomId + "/chat.send",
                "{\"content\":\"" + marker + "\"}" )).isInstanceOf(RuntimeException.class);
        assertThat(chats.findTop50ByRoomIdOrderByIdDesc(roomId)).isEmpty();
        assertThatThrownBy(() -> connect(cookie)).isInstanceOf(Exception.class);
    }

    @Test void logoutClosesAllTabsButKeepsOtherHttpSessionForSameMember() throws Exception {
        String firstCookie = login();
        String otherCookie = login();
        var tab1 = connect(firstCookie);
        var tab2 = connect(firstCookie);
        var otherDevice = connect(otherCookie);
        var otherInbox = subscribe(otherDevice);
        assertThat(post("/api/logout", firstCookie).statusCode()).isEqualTo(204);
        assertThat(meStatus(firstCookie)).isEqualTo(401);
        assertThat(meStatus(otherCookie)).isEqualTo(200);
        assertClosed(tab1);
        assertClosed(tab2);
        assertThat(post("/api/logout", firstCookie).statusCode()).isEqualTo(204);
        assertThat(otherDevice.isConnected()).isTrue();
        String marker = "other-session-" + UUID.randomUUID();
        broker.convertAndSend("/topic/rooms/" + roomId + "/chat", marker);
        assertThat(otherInbox.poll(5, TimeUnit.SECONDS)).isEqualTo(marker);
    }

    @Test void realContainerIdleExpiryClosesExistingConnection() throws Exception {
        String cookie = login();
        var socket = connect(cookie);
        subscribe(socket);
        assertThat(post("/__revocation/expire-soon", cookie).statusCode()).isEqualTo(204);
        // No invalidate/event injection or HTTP request after setting timeout: Tomcat's sweep expires it.
        await().atMost(Duration.ofSeconds(35)).untilAsserted(() -> {
            // A closed transport alone does not prove that HTTP session expiry has completed.
            // Reading creation time neither sends a request nor extends the idle timeout.
            assertThatThrownBy(() -> sessionController.expiringSession.getCreationTime())
                    .isInstanceOf(IllegalStateException.class);
            assertThat(socket.isConnected()).isFalse();
        });
        assertThat(meStatus(cookie)).isEqualTo(401);
        assertThatThrownBy(() -> connect(cookie)).isInstanceOf(Exception.class);
    }

    @Test void invalidationBetweenAuthenticationAndUpgradeCannotLeaveLiveConnection() throws Exception {
        assertHandshakeRace("/__revocation/invalidate"); // controlled invalidation, not natural expiry
    }

    @Test void logoutBetweenAuthenticationAndUpgradeCannotLeaveLiveConnection() throws Exception {
        assertHandshakeRace("/api/logout");
    }

    private void assertHandshakeRace(String terminationPath) throws Exception {
        String cookie = login();
        Gate gate = new Gate();
        handshakeGate.next.set(gate);
        try (var executor = Executors.newSingleThreadExecutor()) {
            Future<StompSession> connecting = executor.submit(() -> connect(cookie));
            try {
                assertThat(gate.entered.await(10, TimeUnit.SECONDS)).isTrue();
                assertThat(gate.authenticated).isTrue();
                assertThat(post(terminationPath, cookie).statusCode()).isEqualTo(204);
            } finally {
                gate.release.countDown();
            }
            try {
                assertClosed(connecting.get(20, TimeUnit.SECONDS));
            } catch (ExecutionException expectedRejection) {
                // An HTTP rejection or STOMP CONNECT rejection is also a valid result.
                assertRejectionIsNotTimeout(expectedRejection);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/logout", "/__revocation/invalidate"})
    void sessionEndAfterHandshakeStateCaptureRejectsLateRegistration(String terminationPath) throws Exception {
        String cookie = login();
        Gate gate = new Gate();
        doAnswer(invocation -> {
            invocation.callRealMethod();
            org.springframework.web.socket.WebSocketSession socket = invocation.getArgument(0);
            gate.authenticated = HttpSessionWebSocketState.from(socket.getAttributes()) != null;
            gate.entered.countDown();
            if (!gate.release.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("gate timeout");
            return null;
        }).when(sessionRegistry).register(any());
        try (var executor = Executors.newSingleThreadExecutor()) {
            var connecting = executor.submit(() -> connect(cookie));
            try {
                assertThat(gate.entered.await(10, TimeUnit.SECONDS)).isTrue();
                assertThat(gate.authenticated).isTrue();
                assertThat(post(terminationPath, cookie).statusCode()).isEqualTo(204);
            } finally {
                gate.release.countDown();
            }
            try {
                assertClosed(connecting.get(20, TimeUnit.SECONDS));
            } catch (ExecutionException expectedRejection) {
                assertRejectionIsNotTimeout(expectedRejection);
            }
        }
    }

    private void assertRejectionIsNotTimeout(ExecutionException exception) {
        Throwable root = exception;
        while (root.getCause() != null) root = root.getCause();
        assertThat(root).isNotInstanceOf(TimeoutException.class);
        assertThat(String.valueOf(root.getMessage())).doesNotContain("gate timeout");
    }
}
