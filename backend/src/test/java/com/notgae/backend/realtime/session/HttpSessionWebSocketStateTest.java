package com.notgae.backend.realtime.session;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class HttpSessionWebSocketStateTest {
    private WebSocketSession socket(String id) {
        var socket = mock(WebSocketSession.class);
        when(socket.getId()).thenReturn(id);
        when(socket.isOpen()).thenReturn(true);
        return socket;
    }

    @Test void sameHttpSessionSharesStateButOtherSessionsDoNot() {
        var session = new MockHttpSession();
        var state = HttpSessionWebSocketState.getOrCreate(session);
        assertThat(HttpSessionWebSocketState.getOrCreate(session)).isSameAs(state);
        assertThat(HttpSessionWebSocketState.getOrCreate(new MockHttpSession())).isNotSameAs(state);
    }

    @Test void invalidationClosesEveryTabOnceAndLeavesOtherSessionAlone() throws Exception {
        var http = new MockHttpSession();
        var state = HttpSessionWebSocketState.getOrCreate(http);
        var first = socket("first");
        var second = socket("second");
        var other = socket("other");
        state.register(first);
        state.register(second);
        var otherState = HttpSessionWebSocketState.getOrCreate(new MockHttpSession());
        otherState.register(other);
        http.invalidate();
        state.valueUnbound(null); // duplicate destruction notification
        verify(first).close(CloseStatus.POLICY_VIOLATION);
        verify(second).close(CloseStatus.POLICY_VIOLATION);
        verify(other, never()).close(any());
        assertThatThrownBy(state::requireActive).isInstanceOf(AccessDeniedException.class);
        assertThatCode(otherState::requireActive).doesNotThrowAnyException();
    }

    @Test void lateRegistrationAfterInvalidationIsClosedAndCannotReactivateState() throws Exception {
        var http = new MockHttpSession();
        var state = HttpSessionWebSocketState.getOrCreate(http);
        http.invalidate();
        var late = socket("late");
        state.register(late);
        verify(late).close(CloseStatus.POLICY_VIOLATION);
        assertThatThrownBy(() -> HttpSessionWebSocketState.getOrCreate(http))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(state::requireActive).isInstanceOf(AccessDeniedException.class);
    }

    @Test void disconnectedSocketsAreRemovedBeforeSessionExpiry() throws Exception {
        var http = new MockHttpSession();
        var state = HttpSessionWebSocketState.getOrCreate(http);
        var socket = socket("gone");
        state.register(socket);
        state.unregister(socket);
        state.unregister(socket);
        http.invalidate();
        verify(socket, never()).close(any());
    }

    @Test void oneCloseFailureDoesNotPreventClosingOtherTabs() throws Exception {
        var http = new MockHttpSession();
        var state = HttpSessionWebSocketState.getOrCreate(http);
        var broken = socket("broken");
        var healthy = socket("healthy");
        doThrow(new IOException("synthetic transport failure")).when(broken).close(any());
        state.register(broken);
        state.register(healthy);
        assertThatCode(http::invalidate).doesNotThrowAnyException();
        verify(healthy).close(CloseStatus.POLICY_VIOLATION);
        assertThatThrownBy(state::requireActive).isInstanceOf(AccessDeniedException.class);
    }

    @Test void concurrentRegistrationAndExpiryCannotLoseAConnection() throws Exception {
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 30; i++) {
                var http = new MockHttpSession();
                var state = HttpSessionWebSocketState.getOrCreate(http);
                var socket = socket("race-" + i);
                var start = new CountDownLatch(1);
                var registration = executor.submit(() -> { start.await(); state.register(socket); return null; });
                var expiry = executor.submit(() -> { start.await(); http.invalidate(); return null; });
                start.countDown();
                registration.get(5, TimeUnit.SECONDS);
                expiry.get(5, TimeUnit.SECONDS);
                verify(socket).close(CloseStatus.POLICY_VIOLATION);
                assertThatThrownBy(state::requireActive).isInstanceOf(AccessDeniedException.class);
            }
        }
    }

    @Test void expiryCanRaceWithTransportCleanupWithoutHoldingStateLockDuringClose() throws Exception {
        var http = new MockHttpSession();
        var state = HttpSessionWebSocketState.getOrCreate(http);
        var socket = socket("cleanup");
        state.register(socket);
        try (var executor = Executors.newSingleThreadExecutor()) {
            doAnswer(invocation -> {
                executor.submit(() -> state.unregister(socket)).get(5, TimeUnit.SECONDS);
                return null;
            }).when(socket).close(any());
            http.invalidate();
        }
        state.valueUnbound(null);
        verify(socket).close(CloseStatus.POLICY_VIOLATION);
    }
}
