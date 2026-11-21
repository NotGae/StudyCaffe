
package com.notgae.backend.realtime.config;

import com.notgae.backend.realtime.security.StompInboundGuard;
import com.notgae.backend.realtime.session.WebSocketSessionRegistry;
import com.notgae.backend.realtime.session.HttpSessionWebSocketHandshakeInterceptor;
import com.notgae.backend.realtime.session.HttpSessionWebSocketState;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final StompInboundGuard stompInboundGuard;
    private final WebSocketSessionRegistry sessionRegistry;
    private final HttpSessionWebSocketHandshakeInterceptor httpSessionHandshakeInterceptor;

    @Override
    public void registerStompEndpoints(
            StompEndpointRegistry registry
    ) {
        // 기본 same-origin 정책 유지
        registry.addEndpoint("/ws").addInterceptors(httpSessionHandshakeInterceptor);
    }

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry registry
    ) {
        // 클라이언트 -> @MessageMapping
        registry.setApplicationDestinationPrefixes("/app");

        // 서버 -> 구독한 클라이언트
        registry.enableSimpleBroker("/topic");

        // 같은 STOMP 세션에 발행한 메시지의 순서를 보존한다.
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(
            ChannelRegistration registration
    ) {
        registration.interceptors(stompInboundGuard);
    }

    @Override
    public void configureWebSocketTransport(
            WebSocketTransportRegistration registration
    ) {
        registration.addDecoratorFactory(
                (WebSocketHandler handler) ->
                        new WebSocketHandlerDecorator(handler) {

                            @Override
                            public void afterConnectionEstablished(
                                    WebSocketSession session
                            ) throws Exception {

                                sessionRegistry.register(session);

                                try {
                                    super.afterConnectionEstablished(session);
                                    // Bind after delegate initialization so a late close also cleans up STOMP state.
                                    var state = HttpSessionWebSocketState.from(session.getAttributes());
                                    if (state == null) {
                                        session.close(CloseStatus.POLICY_VIOLATION);
                                    } else {
                                        state.register(session);
                                    }
                                } catch (Exception ex) {
                                    sessionRegistry.unregister(session);
                                    var state = HttpSessionWebSocketState.from(session.getAttributes());
                                    if (state != null) state.unregister(session);
                                    throw ex;
                                }
                            }

                            @Override
                            public void afterConnectionClosed(
                                    WebSocketSession session,
                                    CloseStatus closeStatus
                            ) throws Exception {

                                try {
                                    super.afterConnectionClosed(session, closeStatus);
                                } finally {
                                    sessionRegistry.unregister(session);
                                    var state = HttpSessionWebSocketState.from(session.getAttributes());
                                    if (state != null) state.unregister(session);
                                }
                            }
                        });
    }
}
