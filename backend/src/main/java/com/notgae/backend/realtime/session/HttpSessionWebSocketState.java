package com.notgae.backend.realtime.session;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionBindingEvent;
import jakarta.servlet.http.HttpSessionBindingListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One lifecycle per HTTP session, shared by its tabs; never retains the servlet session itself. */
@Slf4j
public final class HttpSessionWebSocketState implements HttpSessionBindingListener {
    public static final String ATTRIBUTE = HttpSessionWebSocketState.class.getName();
    private final Map<String, WebSocketSession> sockets = new HashMap<>();
    private volatile boolean active = true;

    private HttpSessionWebSocketState() {}

    // Called only within the handshake HTTP request. Invalidated sessions throw here.
    public static HttpSessionWebSocketState getOrCreate(HttpSession session) {
        synchronized (session) {
            var state = (HttpSessionWebSocketState) session.getAttribute(ATTRIBUTE);
            if (state == null) {
                state = new HttpSessionWebSocketState();
                session.setAttribute(ATTRIBUTE, state);
            }
            state.requireActive();
            return state;
        }
    }

    public static HttpSessionWebSocketState from(Map<String, Object> attributes) {
        return attributes != null && attributes.get(ATTRIBUTE) instanceof HttpSessionWebSocketState state
                ? state : null;
    }

    public void requireActive() {
        if (!active) throw new AccessDeniedException("HTTP session has ended");
    }

    public void register(WebSocketSession socket) {
        synchronized (this) {
            if (active && socket.isOpen()) {
                sockets.put(socket.getId(), socket);
                return;
            }
        }
        close(socket);
    }

    public synchronized void unregister(WebSocketSession socket) {
        sockets.remove(socket.getId(), socket);
    }

    @Override
    public void valueUnbound(HttpSessionBindingEvent event) {
        List<WebSocketSession> closing;
        synchronized (this) {
            if (!active) return;
            active = false;
            closing = List.copyOf(sockets.values());
            sockets.clear();
        }
        // Close outside the monitor: transport callbacks may unregister on another thread.
        closing.forEach(HttpSessionWebSocketState::close);
    }

    private static void close(WebSocketSession socket) {
        try {
            if (socket.isOpen()) socket.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException | IllegalStateException ex) {
            log.warn("WebSocket close after HTTP session end failed: webSocketId={}", socket.getId(), ex);
        }
    }
}
