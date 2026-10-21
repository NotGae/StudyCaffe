
package com.notgae.backend.realtime.listener;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;

import lombok.extern.slf4j.Slf4j;

import org.springframework.context.event.EventListener;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

@Slf4j
@Component
public class WebSocketSessionEventListener {

    @EventListener
    public void handleConnected(SessionConnectedEvent event) {

        Principal principal = event.getUser();

        if (principal instanceof Authentication authentication
                && authentication.isAuthenticated()
                && authentication.getPrincipal()
                instanceof CustomOAuth2User oauthUser) {

            log.info(
                    "[WebSocket] STOMP 연결 성공 - memberId={}",
                    oauthUser.getMemberId()
            );

            return;
        }

        log.warn(
                "[WebSocket] CONNECTED 이벤트 Principal 확인 실패 - type={}",
                principal == null
                        ? "null"
                        : principal.getClass().getSimpleName()
        );
    }

    @EventListener
    public void handleDisconnected(SessionDisconnectEvent event) {

        log.info(
                "[WebSocket] 연결 종료 - sessionId={}, status={}",
                event.getSessionId(),
                event.getCloseStatus()
        );
    }
}
