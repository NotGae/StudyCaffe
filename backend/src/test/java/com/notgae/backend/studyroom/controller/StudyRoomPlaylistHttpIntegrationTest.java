package com.notgae.backend.studyroom.controller;

import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import com.notgae.backend.studyroom.service.StudyRoomService;

import com.notgae.backend.studyroom.service.StudyRoomVideoMetadataAttemptLimiter;
import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.youtube.YoutubeVideoMetadataClient;
import jakarta.servlet.http.HttpServletRequest;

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
import org.springframework.web.bind.annotation.*;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.http.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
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
        StudyRoomPlaylistHttpIntegrationTest.TestInfrastructure.class
)
class StudyRoomPlaylistHttpIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playlist_http_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestInfrastructure {

        @Bean
        @Primary
        CacheManager playlistTestCacheManager() {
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
        public ResponseEntity<Void> login(
                @PathVariable UUID memberId,
                HttpServletRequest request
        ) {
            var principal = new CustomOAuth2User(
                    memberId,
                    Map.of("sub", "test-user"),
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );

            var authentication =
                    new UsernamePasswordAuthenticationToken(
                            principal,
                            "N/A",
                            principal.getAuthorities()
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

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomService roomService;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    @MockitoBean
    private YoutubeVideoMetadataClient youtubeClient;

    @MockitoBean
    private StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    private final HttpClient httpClient =
            HttpClient.newHttpClient();

    private UUID ownerId;
    private UUID guestId;
    private UUID outsiderId;
    private Long roomId;

    private String ownerCookie;
    private String guestCookie;
    private String outsiderCookie;

    private static final String VIDEO_A =
            "https://youtu.be/dQw4w9WgXcQ";

    private static final String VIDEO_B =
            "https://youtu.be/jNQXAC9IVRw";

    // =========================================
    // Fixture
    // =========================================

    @BeforeEach
    void setUp() throws Exception {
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

        ownerId = createMember("owner").getId();
        guestId = createMember("guest").getId();
        outsiderId = createMember("outsider").getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "유튜브 REST 통합 테스트",
                        "실제 HTTP API 검증",
                        5
                )
        ).id();

        roomService.join(roomId, guestId);

        ownerCookie = issueCookie(ownerId);
        guestCookie = issueCookie(guestId);
        outsiderCookie = issueCookie(outsiderId);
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
                null
        );

        assertThat(response.statusCode()).isEqualTo(204);

        return response.headers()
                .allValues("set-cookie")
                .stream()
                .map(value -> value.split(";", 2)[0])
                .filter(value -> value.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("JSESSIONID 발급 실패")
                );
    }

    private HttpResponse<String> request(
            String method,
            String path,
            String cookie,
            String json
    ) throws Exception {

        HttpRequest.Builder builder =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:" + port + path
                        )
                );

        if (cookie != null) {
            builder.header("Cookie", cookie);
        }

        if (json != null) {
            builder.header("Content-Type", "application/json");
        }

        if ("GET".equals(method)) {
            builder.GET();
        } else {
            builder.method(
                    method,
                    json == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(json)
            );
        }

        return httpClient.send(
                withCsrf(builder.build()),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private String path(String suffix) {
        return "/api/study-rooms/" + roomId + suffix;
    }

    private void enableWatch() throws Exception {

        HttpResponse<String> response = request(
                "PATCH",
                path("/watch-settings"),
                ownerCookie,
                """
                {"enabled":true}
                """
        );

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"watchEnabled\":true");
    }

    private long addVideo(
            String cookie,
            String url
    ) throws Exception {

        HttpResponse<String> response = request(
                "POST",
                path("/playlist/items"),
                cookie,
                """
                {"url":"%s"}
                """.formatted(url)
        );

        assertThat(response.statusCode()).isEqualTo(201);

        return responseIds(response.body()).getFirst();
    }

    private List<Long> responseIds(String json) {

        Pattern pattern =
                Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

        Matcher matcher = pattern.matcher(json);

        List<Long> ids = new ArrayList<>();

        while (matcher.find()) {
            ids.add(Long.parseLong(matcher.group(1)));
        }

        return ids;
    }

    // =========================================
    // 1. 인증 확인
    // =========================================

    @Test
    void unauthenticatedRequests_areRejected()
            throws Exception {

        assertThat(
                request(
                        "GET",
                        path("/playlist"),
                        null,
                        null
                ).statusCode()
        ).isEqualTo(401);

        assertThat(
                request(
                        "PATCH",
                        path("/watch-settings"),
                        null,
                        "{\"enabled\":true}"
                ).statusCode()
        ).isEqualTo(401);
    }

    // =========================================
    // 2. OFF 상태 등록 금지
    // =========================================

    @Test
    void watchDisabled_blocksOwnerAndGuest()
            throws Exception {

        HttpResponse<String> snapshot = request(
                "GET",
                path("/playlist"),
                guestCookie,
                null
        );

        assertThat(snapshot.statusCode()).isEqualTo(200);
        assertThat(snapshot.body())
                .contains("\"watchEnabled\":false");

        for (String cookie : List.of(
                ownerCookie, guestCookie
        )) {
            HttpResponse<String> response = request(
                    "POST",
                    path("/playlist/items"),
                    cookie,
                    """
                    {"url":"https://youtu.be/dQw4w9WgXcQ"}
                    """
            );

            assertThat(response.statusCode()).isEqualTo(403);
        }
    }

    // =========================================
    // 3. 방장 설정 ON, 회원 등록, 삭제
    // =========================================

    @Test
    void ownerEnables_guestAdds_ownerDeletes()
            throws Exception {

        enableWatch();

        long itemId = addVideo(guestCookie, VIDEO_A);

        HttpResponse<String> snapshot = request(
                "GET",
                path("/playlist"),
                ownerCookie,
                null
        );

        assertThat(snapshot.statusCode()).isEqualTo(200);
        assertThat(snapshot.body())
                .contains("\"videoId\":\"dQw4w9WgXcQ\"");

        HttpResponse<String> deleted = request(
                "DELETE",
                path("/playlist/items/" + itemId),
                ownerCookie,
                null
        );

        assertThat(deleted.statusCode()).isEqualTo(204);
        assertThat(deleted.body()).isEmpty();

        HttpResponse<String> after = request(
                "GET",
                path("/playlist"),
                ownerCookie,
                null
        );

        assertThat(responseIds(after.body())).isEmpty();
    }

    // =========================================
    // 4. 중복 영상 및 잘못된 URL
    // =========================================

    @Test
    void duplicateAndInvalidUrl_areRejected()
            throws Exception {

        enableWatch();

        addVideo(guestCookie, VIDEO_A);

        HttpResponse<String> duplicate = request(
                "POST",
                path("/playlist/items"),
                ownerCookie,
                """
                {"url":"https://www.youtube.com/watch?v=dQw4w9WgXcQ"}
                """
        );

        assertThat(duplicate.statusCode()).isEqualTo(409);

        HttpResponse<String> invalid = request(
                "POST",
                path("/playlist/items"),
                guestCookie,
                """
                {"url":"https://youtube.com.evil.test/watch?v=dQw4w9WgXcQ"}
                """
        );

        assertThat(invalid.statusCode()).isEqualTo(400);

        HttpResponse<String> snapshot = request(
                "GET",
                path("/playlist"),
                ownerCookie,
                null
        );

        assertThat(responseIds(snapshot.body())).hasSize(1);
    }

    // =========================================
    // 5. 비가입자 차단
    // =========================================

    @Test
    void outsider_cannotAccessPlaylist()
            throws Exception {

        enableWatch();

        assertThat(
                request(
                        "GET",
                        path("/playlist"),
                        outsiderCookie,
                        null
                ).statusCode()
        ).isEqualTo(403);

        assertThat(
                request(
                        "POST",
                        path("/playlist/items"),
                        outsiderCookie,
                        """
                        {"url":"https://youtu.be/dQw4w9WgXcQ"}
                        """
                ).statusCode()
        ).isEqualTo(403);
    }

    // =========================================
    // 6. 삭제 및 순서 변경 권한
    // =========================================

    @Test
    void deletionAndReordering_followPermissions()
            throws Exception {

        enableWatch();

        long ownerItem = addVideo(ownerCookie, VIDEO_A);
        long guestItem = addVideo(guestCookie, VIDEO_B);

        // 일반 회원은 방장 영상을 삭제할 수 없다.
        assertThat(
                request(
                        "DELETE",
                        path("/playlist/items/" + ownerItem),
                        guestCookie,
                        null
                ).statusCode()
        ).isEqualTo(403);

        String reordered = """
                {"itemIds":[%d,%d]}
                """.formatted(guestItem, ownerItem);

        // 일반 회원은 순서를 변경할 수 없다.
        assertThat(
                request(
                        "PATCH",
                        path("/playlist/items/order"),
                        guestCookie,
                        reordered
                ).statusCode()
        ).isEqualTo(403);

        // 방장은 순서를 변경할 수 있다.
        HttpResponse<String> success = request(
                "PATCH",
                path("/playlist/items/order"),
                ownerCookie,
                reordered
        );

        assertThat(success.statusCode()).isEqualTo(200);
        assertThat(responseIds(success.body()))
                .containsExactly(guestItem, ownerItem);

        // 방장은 전체 재생목록을 관리할 수 있다.
        assertThat(
                request(
                        "DELETE",
                        path("/playlist/items/" + guestItem),
                        ownerCookie,
                        null
                ).statusCode()
        ).isEqualTo(204);
    }

    // =========================================
    // 7. 일반 회원의 같이보기 설정 변경 금지
    // =========================================

    @Test
    void guest_cannotChangeWatchSettings()
            throws Exception {

        HttpResponse<String> response = request(
                "PATCH",
                path("/watch-settings"),
                guestCookie,
                """
                {"enabled":true}
                """
        );

        assertThat(response.statusCode()).isEqualTo(403);

        HttpResponse<String> snapshot = request(
                "GET",
                path("/playlist"),
                ownerCookie,
                null
        );

        assertThat(snapshot.body())
                .contains("\"watchEnabled\":false");
    }
}