
package com.notgae.backend.realtime;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.session.WebSocketSessionRegistry;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.service.StudyRoomService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
        }
)
@Import(
        StudyRoomAccessRevocationIntegrationTest.TestCacheConfig.class
)
class StudyRoomAccessRevocationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("studyroom_revoke_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {

        @Bean
        @Primary
        CacheManager revocationTestCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired
    StudyRoomService roomService;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    StudyRoomMemberRepository roomMemberRepository;

    @Autowired
    WebSocketSessionRegistry sessionRegistry;

    @Autowired
    TransactionTemplate transactionTemplate;

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;

    @BeforeEach
    void createCommittedFixtures() {

        // 테스트 클래스에 @Transactional을 붙이지 않는다.
        // 각 Service 호출이 실제로 커밋되도록 한다.

        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "owner-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "owner-" + suffix
                )
        );

        Member guest = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "guest-" + suffix + "@test.local",
                        "회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "guest-" + suffix
                )
        );

        ownerId = owner.getId();
        guestId = guest.getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "이벤트 통합 테스트",
                        "커밋/롤백",
                        3
                )
        ).id();

        roomService.join(roomId, guestId);
    }

    // ==============================
    // 테스트용 WebSocket 세션 등록
    // ==============================

    private WebSocketSession registeredConnection(
            UUID memberId
    ) {

        CustomOAuth2User user = new CustomOAuth2User(
                memberId,
                Map.of("sub", "test-user"),
                List.of(
                        new SimpleGrantedAuthority("ROLE_USER")
                )
        );

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        user,
                        "N/A",
                        user.getAuthorities()
                );

        WebSocketSession socket =
                mock(WebSocketSession.class);

        when(socket.getId())
                .thenReturn(UUID.randomUUID().toString());

        when(socket.getPrincipal())
                .thenReturn(authentication);

        when(socket.isOpen())
                .thenReturn(true);

        sessionRegistry.register(socket);

        return socket;
    }

    // ==============================
    // 1. 탈퇴 COMMIT
    // ==============================

    @Test
    void leave_commit_removesMembershipAndClosesSocket()
            throws IOException {

        // given
        WebSocketSession socket =
                registeredConnection(guestId);

        try {

            // when
            roomService.leave(roomId, guestId);

            // then
            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    guestId
                            )
            ).isFalse();

            verify(socket).close(
                    CloseStatus.POLICY_VIOLATION
            );

        } finally {

            sessionRegistry.unregister(socket);
        }
    }

    // ==============================
    // 2. 탈퇴 ROLLBACK
    // ==============================

    @Test
    void leave_rollback_preservesMembershipAndSocket()
            throws IOException {

        // given
        WebSocketSession socket =
                registeredConnection(guestId);

        try {

            // when
            transactionTemplate.executeWithoutResult(tx -> {

                roomService.leave(roomId, guestId);

                // 커밋 전에는 연결을 종료하면 안 된다.
                assertThatCode(() ->
                        verify(socket, never())
                                .close(any(CloseStatus.class))
                ).doesNotThrowAnyException();

                // 트랜잭션 롤백
                tx.setRollbackOnly();
            });

            // then
            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    guestId
                            )
            ).isTrue();

            // AFTER_COMMIT 리스너가 실행되지 않아야 한다.
            verify(socket, never())
                    .close(any(CloseStatus.class));

        } finally {

            sessionRegistry.unregister(socket);
        }
    }

    // ==============================
    // 3. 방 폐쇄 COMMIT
    // ==============================

    @Test
    void close_commit_removesOwnerMembershipAndClosesSocket()
            throws IOException {

        // 방장 혼자 남아야 폐쇄할 수 있다.
        roomService.leave(roomId, guestId);

        WebSocketSession socket =
                registeredConnection(ownerId);

        try {

            // when
            roomService.close(roomId, ownerId);

            // then
            assertThat(
                    roomRepository.findById(roomId)
                            .orElseThrow()
                            .getStatus()
            ).isEqualTo(StudyRoomStatus.CLOSED);

            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    ownerId
                            )
            ).isFalse();

            verify(socket).close(
                    CloseStatus.POLICY_VIOLATION
            );

        } finally {

            sessionRegistry.unregister(socket);
        }
    }

    // ==============================
    // 4. 방 폐쇄 ROLLBACK
    // ==============================

    @Test
    void close_rollback_preservesActiveRoomAndOwnerSocket()
            throws IOException {

        // 방장을 제외한 회원 탈퇴
        roomService.leave(roomId, guestId);

        WebSocketSession socket =
                registeredConnection(ownerId);

        try {

            // when
            transactionTemplate.executeWithoutResult(tx -> {

                roomService.close(roomId, ownerId);

                // 커밋 전에는 연결 종료가 발생하면 안 됨
                assertThatCode(() ->
                        verify(socket, never())
                                .close(any(CloseStatus.class))
                ).doesNotThrowAnyException();

                tx.setRollbackOnly();
            });

            // then
            assertThat(
                    roomRepository.findById(roomId)
                            .orElseThrow()
                            .getStatus()
            ).isEqualTo(StudyRoomStatus.ACTIVE);

            assertThat(
                    roomMemberRepository
                            .existsByRoomIdAndMemberId(
                                    roomId,
                                    ownerId
                            )
            ).isTrue();

            verify(socket, never())
                    .close(any(CloseStatus.class));

        } finally {

            sessionRegistry.unregister(socket);
        }
    }
}
