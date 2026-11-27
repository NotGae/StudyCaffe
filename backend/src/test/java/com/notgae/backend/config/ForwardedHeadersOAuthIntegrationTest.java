package com.notgae.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * POST-03 real embedded Tomcat (RANDOM_PORT) verification for
 * server.forward-headers-strategy=native (Tomcat RemoteIpValve):
 * - HTTP localhost preserved
 * - HTTPS reverse proxy Google/Naver OAuth2 redirect_uri & Secure cookies
 * - External port handling
 * - Invalid X-Forwarded-Proto defense
 * - Existing CSRF, REST, WS, and POST-02 prod Swagger blocking preserved
 */
@Testcontainers
@ActiveProfiles("prod")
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
@Import(ForwardedHeadersOAuthIntegrationTest.TestCacheConfig.class)
class ForwardedHeadersOAuthIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("forwarded_headers_test")
            .withUsername("test")
            .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {
        @Bean
        @Primary
        CacheManager forwardedTestCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @LocalServerPort
    int port;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private HttpResponse<String> get(String path, String... headers) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + path)
        ).GET();
        for (int i = 0; i < headers.length; i += 2) {
            builder.header(headers[i], headers[i + 1]);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String extractRedirectUri(HttpResponse<String> response) {
        String location = response.headers().firstValue("Location").orElseThrow();
        String query = URI.create(location).getRawQuery();
        for (String pair : query.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0 && "redirect_uri".equals(pair.substring(0, idx))) {
                return URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
            }
        }
        throw new AssertionError("redirect_uri not found in Location: " + location);
    }

    @Test
    void localhostHttp_withoutForwardedHeaders_usesHttpRedirectUriAndNonSecureCookie() throws Exception {
        HttpResponse<String> google = get("/oauth2/authorization/google");
        assertThat(google.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(google))
                .isEqualTo("http://127.0.0.1:" + port + "/login/oauth2/code/google");

        HttpResponse<String> naver = get("/oauth2/authorization/naver");
        assertThat(naver.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(naver))
                .isEqualTo("http://127.0.0.1:" + port + "/login/oauth2/code/naver");

        List<String> cookies = google.headers().allValues("set-cookie");
        assertThat(cookies).anySatisfy(c -> {
            assertThat(c).startsWith("JSESSIONID=");
            assertThat(c.toLowerCase()).doesNotContain("; secure");
        });
    }

    @Test
    void localhostHttp_withForwardedHostAndPort3000_preservesHttpAndPort3000() throws Exception {
        HttpResponse<String> google = get(
                "/oauth2/authorization/google",
                "X-Forwarded-Host", "localhost:3000",
                "X-Forwarded-Proto", "http",
                "X-Forwarded-Port", "3000"
        );
        assertThat(google.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(google))
                .isEqualTo("http://localhost:3000/login/oauth2/code/google");
    }

    @Test
    void httpsReverseProxy_googleAndNaverUseHttpsRedirectUriAndSecureSessionCookie() throws Exception {
        HttpResponse<String> google = get(
                "/oauth2/authorization/google",
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "studycaffe.example.com"
        );
        assertThat(google.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(google))
                .isEqualTo("https://studycaffe.example.com/login/oauth2/code/google");

        List<String> googleCookies = google.headers().allValues("set-cookie");
        assertThat(googleCookies).anySatisfy(c -> {
            assertThat(c).startsWith("JSESSIONID=");
            assertThat(c.toLowerCase()).contains("; secure");
        });

        HttpResponse<String> naver = get(
                "/oauth2/authorization/naver",
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "studycaffe.example.com"
        );
        assertThat(naver.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(naver))
                .isEqualTo("https://studycaffe.example.com/login/oauth2/code/naver");
    }

    @Test
    void httpsReverseProxy_withExternalPort_preservesHttpsAndCustomPort() throws Exception {
        HttpResponse<String> google = get(
                "/oauth2/authorization/google",
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "studycaffe.example.com:8443",
                "X-Forwarded-Port", "8443"
        );
        assertThat(google.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(google))
                .isEqualTo("https://studycaffe.example.com:8443/login/oauth2/code/google");
    }

    @Test
    void invalidForwardedProto_doesNotUpgradeToHttps() throws Exception {
        HttpResponse<String> google = get(
                "/oauth2/authorization/google",
                "X-Forwarded-Proto", "evil-proto"
        );
        assertThat(google.statusCode()).isEqualTo(302);
        assertThat(extractRedirectUri(google))
                .startsWith("http://");
    }

    @Test
    void httpsProxy_csrfCookieAndRestWsAndProdSwaggerRemainIntact() throws Exception {
        // CSRF under HTTPS proxy sets XSRF-TOKEN with Secure
        HttpResponse<String> csrfHttps = get(
                "/api/csrf",
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "studycaffe.example.com"
        );
        assertThat(csrfHttps.statusCode()).isEqualTo(204);
        assertThat(csrfHttps.headers().allValues("set-cookie")).anySatisfy(c -> {
            assertThat(c).startsWith("XSRF-TOKEN=");
            assertThat(c.toLowerCase()).contains("; secure");
        });

        // Public REST API works
        assertThat(get("/api/study-rooms").statusCode()).isEqualTo(200);

        // Unauthenticated WS remains 401
        assertThat(get("/ws").statusCode()).isEqualTo(401);

        // POST-02 prod Swagger blocking remains intact
        assertThat(get("/swagger-ui/index.html").statusCode()).isEqualTo(401);
        assertThat(get("/v3/api-docs").statusCode()).isEqualTo(401);
    }
}
