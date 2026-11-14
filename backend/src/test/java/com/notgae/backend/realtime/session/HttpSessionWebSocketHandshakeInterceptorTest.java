package com.notgae.backend.realtime.session;

import org.junit.jupiter.api.Test;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import java.util.HashMap;
import static org.assertj.core.api.Assertions.*;

class HttpSessionWebSocketHandshakeInterceptorTest {
    private final HttpSessionWebSocketHandshakeInterceptor interceptor = new HttpSessionWebSocketHandshakeInterceptor();

    @Test void missingSessionIsRejectedWithoutCreatingOne() {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        assertThat(interceptor.beforeHandshake(new ServletServerHttpRequest(request),
                new ServletServerHttpResponse(response), null, new HashMap<>())).isFalse();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(request.getSession(false)).isNull();
    }

    @Test void stateCopiedDuringHandshakeSeesSubsequentSessionInvalidation() {
        var http = new MockHttpSession();
        var request = new MockHttpServletRequest();
        request.setSession(http);
        var attributes = new HashMap<String, Object>();
        assertThat(interceptor.beforeHandshake(new ServletServerHttpRequest(request),
                new ServletServerHttpResponse(new MockHttpServletResponse()), null, attributes)).isTrue();
        var state = HttpSessionWebSocketState.from(attributes);
        http.invalidate();
        assertThatThrownBy(state::requireActive).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }
}
