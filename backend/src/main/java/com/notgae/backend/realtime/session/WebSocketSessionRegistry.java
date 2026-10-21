
package com.notgae.backend.realtime.session;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Slf4j
@Component
public class WebSocketSessionRegistry {

    // memberId -> (webSocketSessionId -> WebSocketSession)
    private final ConcurrentMap<
            UUID,
            ConcurrentMap<String, WebSocketSession>
            > sessions = new ConcurrentHashMap<>();

    public void register(WebSocketSession session) {

        UUID memberId = resolveMemberId(session);

        if (memberId == null) {
            return;
        }

        sessions.compute(memberId, (key, current) -> {
            if (current == null) {
                current = new ConcurrentHashMap<>();
            }

            current.put(session.getId(), session);
            return current;
        });

        log.debug(
                "WebSocket registered: memberId={}, sessionId={}",
                memberId,
                session.getId()
        );
    }

    public void unregister(WebSocketSession session) {

        UUID memberId = resolveMemberId(session);

        if (memberId == null) {
            return;
        }

        sessions.computeIfPresent(memberId, (key, current) -> {
            current.remove(session.getId(), session);

            return current.isEmpty()
                    ? null
                    : current;
        });
    }

    public void closeAllForMember(UUID memberId) {

        ConcurrentMap<String, WebSocketSession> memberSessions =
                sessions.get(memberId);

        if (memberSessions == null) {
            return;
        }

        for (WebSocketSession session
                : List.copyOf(memberSessions.values())) {

            try {
                if (session.isOpen()) {
                    session.close(
                            CloseStatus.POLICY_VIOLATION
                    );
                }
            } catch (IOException | IllegalStateException ex) {
                log.warn(
                        "WebSocket close failed: memberId={}, sessionId={}",
                        memberId,
                        session.getId(),
                        ex
                );
            }
        }
    }

    private UUID resolveMemberId(WebSocketSession session) {

        Principal principal = session.getPrincipal();

        if (principal instanceof Authentication authentication
                && authentication.getPrincipal()
                instanceof CustomOAuth2User user) {

            return user.getMemberId();
        }

        return null;
    }
}
