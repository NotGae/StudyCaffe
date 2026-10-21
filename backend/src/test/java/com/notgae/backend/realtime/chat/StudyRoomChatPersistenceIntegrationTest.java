package com.notgae.backend.realtime.chat;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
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

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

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
        StudyRoomChatPersistenceIntegrationTest.TestCacheConfig.class
)
class StudyRoomChatPersistenceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("studyroom_chat_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {

        @Bean
        @Primary
        CacheManager chatTestCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomChatService chatService;
    @Autowired StudyRoomChatMessageRepository chatRepository;

    @Test
    void send_persistsMessageInPostgreSQL() {

        // given
        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "chat-" + suffix + "@test.local",
                        "채팅테스트",
                        null,
                        OAuthProvider.GOOGLE,
                        "chat-" + suffix
                )
        );

        UUID memberId = owner.getId();

        Long roomId = roomService.create(
                memberId,
                new StudyRoomCreateRequest(
                        "채팅 통합 테스트",
                        "PostgreSQL 저장 확인",
                        5
                )
        ).id();

        // when
        chatService.send(
                roomId,
                memberId,
                "첫 번째 채팅입니다."
        );

        chatService.send(
                roomId,
                memberId,
                "두 번째 채팅입니다."
        );

        // then
        List<StudyRoomChatMessage> messages =
                chatRepository.findTop50ByRoomIdOrderByIdDesc(
                        roomId
                );

        assertThat(messages).hasSize(2);

        // ID 내림차순이므로 두 번째 메시지가 먼저 나옴
        assertThat(messages.get(0).getContent())
                .isEqualTo("두 번째 채팅입니다.");

        assertThat(messages.get(1).getContent())
                .isEqualTo("첫 번째 채팅입니다.");

        assertThat(messages.get(0).getSender().getId())
                .isEqualTo(memberId);

        assertThat(messages.get(0).getId())
                .isNotNull();

        assertThat(messages.get(0).getCreatedAt())
                .isNotNull();
    }
}
