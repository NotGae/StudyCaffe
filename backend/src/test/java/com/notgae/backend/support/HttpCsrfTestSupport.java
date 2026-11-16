package com.notgae.backend.support;

import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Real HTTP bootstrap for business fixtures, not for CSRF rejection tests. */
public final class HttpCsrfTestSupport {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private HttpCsrfTestSupport() {}

    public static HttpRequest withCsrf(HttpRequest request) throws Exception {
        if (!Set.of("POST", "PUT", "PATCH", "DELETE").contains(request.method())) return request;

        var bootstrap = HttpRequest.newBuilder(request.uri().resolve("/api/csrf"))
                .timeout(Duration.ofSeconds(15)).GET();
        var sessionCookie = request.headers().firstValue("Cookie");
        sessionCookie.ifPresent(cookie -> bootstrap.header("Cookie", cookie));
        var response = HTTP.send(bootstrap.build(), HttpResponse.BodyHandlers.discarding());
        assertThat(response.statusCode()).isEqualTo(204);
        String csrfCookie = response.headers().allValues("set-cookie").stream()
                .map(value -> value.split(";", 2)[0])
                .filter(value -> value.startsWith("XSRF-TOKEN="))
                .findFirst().orElseThrow(() -> new AssertionError("XSRF-TOKEN cookie not issued"));
        String token = URLDecoder.decode(csrfCookie.substring("XSRF-TOKEN=".length()), StandardCharsets.UTF_8);
        assertThat(token).isNotBlank();
        // Each mutation bootstraps again, including mutations after the test-only login.
        // Copy method/body/timeout/revision headers; replace only the CSRF headers.
        return HttpRequest.newBuilder(request, (name, value) -> true)
                .setHeader("Cookie", sessionCookie.map(cookie -> cookie + "; " + csrfCookie).orElse(csrfCookie))
                .setHeader("X-XSRF-TOKEN", token)
                .build();
    }
}
