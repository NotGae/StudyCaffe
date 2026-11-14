package com.notgae.backend.config;

import com.notgae.backend.BackendApplication;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.slf4j.LoggerFactory;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class SqlLoggingIntegrationTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("sql_logging_test").withUsername("test").withPassword("test");

    static Stream<Arguments> profiles() {
        return Stream.of(
                Arguments.of("", false),
                Arguments.of("prod", false),
                Arguments.of("local", false),
                Arguments.of("sql-debug", false),
                Arguments.of("local,sql-debug", true),
                Arguments.of("prod,local,sql-debug", false),
                Arguments.of("local,sql-debug,prod", false));
    }

    @ParameterizedTest(name = "profiles={0}, sensitive diagnostics={1}")
    @MethodSource("profiles")
    void realDatabaseParametersRespectProfilePolicy(String profiles, boolean debug,
                                                     CapturedOutput output) {
        // Use the real application/config files; only external connections and credentials
        // are replaced. No logging level or JPA diagnostics property is overridden here.
        try (var context = new SpringApplicationBuilder(BackendApplication.class).run(
                "--spring.config.location=classpath:/",
                "--spring.profiles.active=" + profiles,
                "--server.port=0",
                "--spring.datasource.url=" + postgres.getJdbcUrl(),
                "--spring.datasource.username=" + postgres.getUsername(),
                "--spring.datasource.password=" + postgres.getPassword(),
                "--spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "--spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "--spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "--spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret",
                "--notgae.playlist.recovery.enabled=false",
                "--notgae.playlist.completion.enabled=false",
                "--notgae.playlist.owner-offline.enabled=false")) {
            assertThat(context.isActive()).isTrue();
            assertThat(LoggerFactory.getLogger("org.hibernate.SQL").isDebugEnabled()).isEqualTo(debug);
            assertThat(LoggerFactory.getLogger("org.hibernate.orm.jdbc.bind").isTraceEnabled()).isEqualTo(debug);
            assertThat(LoggerFactory.getLogger("org.hibernate.orm.jdbc.extract").isTraceEnabled()).isFalse();
            var emf = context.getBean(EntityManagerFactory.class);
            assertThat(emf.unwrap(SessionFactoryImplementor.class).getJdbcServices()
                    .getSqlStatementLogger().isLogToStdout()).isFalse();
            assertThat(emf.unwrap(SessionFactory.class).getStatistics().isStatisticsEnabled()).isEqualTo(debug);

            String suffix = UUID.randomUUID().toString();
            String email = "synthetic-" + suffix + "@example.invalid";
            String name = "synthetic-name-" + suffix;
            String providerId = "synthetic-provider-" + suffix;
            String chat = "synthetic-chat-" + suffix;
            // Fake hash marker only: no real password, personal data, or remote OAuth call.
            String hash = "synthetic-hash-" + suffix;
            var members = context.getBean(MemberRepository.class);
            var rooms = context.getBean(StudyRoomRepository.class);
            var chats = context.getBean(StudyRoomChatMessageRepository.class);
            Member member = members.saveAndFlush(Member.createOAuthMember(email, name,
                    null, OAuthProvider.GOOGLE, providerId));
            StudyRoom room = rooms.saveAndFlush(StudyRoom.builder().owner(member)
                    .name("SQL logging fixture").capacity(2)
                    .visibility(StudyRoomVisibility.PRIVATE).passwordHash(hash).build());
            var message = chats.saveAndFlush(StudyRoomChatMessage.create(room, member, chat, Instant.now()));
            assertThat(chats.findById(message.getId()).orElseThrow().getContent()).isEqualTo(chat);
            assertThat(members.findById(member.getId()).orElseThrow().getEmail()).isEqualTo(email);
            assertThat(rooms.findById(room.getId()).orElseThrow().getPasswordHash()).isEqualTo(hash);

            String errorMarker = "synthetic-diagnostic-" + suffix;
            LoggerFactory.getLogger("com.notgae.backend.logging.probe")
                    .error(errorMarker, new IllegalStateException("synthetic-stack-trace"));
            assertThat(output.getAll()).contains(errorMarker, "IllegalStateException: synthetic-stack-trace");
            if (debug) {
                // Positive control: the DB writes actually pass the markers through bind logging.
                assertThat(output.getAll()).contains(email, name, providerId, chat, hash);
            } else {
                assertThat(output.getAll()).doesNotContain(email, name, providerId, chat, hash);
            }
        }
    }
}
