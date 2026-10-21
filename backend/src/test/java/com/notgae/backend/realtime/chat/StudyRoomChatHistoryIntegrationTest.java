package com.notgae.backend.realtime.chat;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatMessageResponse;
import com.notgae.backend.realtime.chat.service.StudyRoomChatQueryService;
import com.notgae.backend.realtime.chat.service.StudyRoomChatService;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.service.StudyRoomService;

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
import org.springframework.security.access.AccessDeniedException;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest(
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
        StudyRoomChatHistoryIntegrationTest.TestCacheConfig.class
)
class StudyRoomChatHistoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("studyroom_chat_history_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {

        @Bean
        @Primary
        CacheManager historyTestCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomService roomService;

    @Autowired
    StudyRoomChatService chatService;

    @Autowired
    StudyRoomChatQueryService queryService;

    @Test
    void history_cursorPaginationAndMembership() {

        // given
        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "history-" + suffix + "@test.local",
                        "테스트 방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "history-" + suffix
                )
        );

        UUID ownerId = owner.getId();

        Long roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "채팅 기록 테스트",
                        "커서 페이지네이션",
                        5
                )
        ).id();

        // 실제 채팅 5개 저장
        for (int i = 1; i <= 5; i++) {
            chatService.send(
                    roomId,
                    ownerId,
                    "message-" + i
            );
        }

        // when: 첫 페이지
        var first = queryService.getHistory(
                roomId, ownerId, null, 2
        );

        // then
        assertThat(first.messages())
                .extracting(StudyRoomChatMessageResponse::content)
                .containsExactly("message-4", "message-5");

        assertThat(first.hasNext()).isTrue();
        assertThat(first.nextCursor()).isEqualTo(
                first.messages().get(0).id()
        );

        // when: 두 번째 페이지
        var second = queryService.getHistory(
                roomId, ownerId, first.nextCursor(), 2
        );

        assertThat(second.messages())
                .extracting(StudyRoomChatMessageResponse::content)
                .containsExactly("message-2", "message-3");

        assertThat(second.hasNext()).isTrue();

        // when: 마지막 페이지
        var third = queryService.getHistory(
                roomId, ownerId, second.nextCursor(), 2
        );

        assertThat(third.messages())
                .extracting(StudyRoomChatMessageResponse::content)
                .containsExactly("message-1");

        assertThat(third.hasNext()).isFalse();
        assertThat(third.nextCursor()).isNull();

        // 다른 회원은 이 방의 채팅 기록 조회 불가
        UUID outsiderId = UUID.randomUUID();

        assertThatThrownBy(() ->
                queryService.getHistory(
                        roomId,
                        outsiderId,
                        null,
                        30
                )
        ).isInstanceOf(AccessDeniedException.class);
    }
}
