package com.notgae.backend.studyroom.repository;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;

import org.junit.jupiter.api.DisplayName;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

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
@Import(StudyRoomMembershipConstraintIntegrationTest.TestConfig.class)
class StudyRoomMembershipConstraintIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("room_membership_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    StudyRoomMemberRepository roomMemberRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Member createMember() {
        String suffix = UUID.randomUUID().toString();

        return memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "room-" + suffix + "@test.local",
                        "테스트 회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "room-" + suffix
                )
        );
    }

    private StudyRoom createRoom(Member owner) {
        return roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(owner)
                        .name("UNIQUE 제약 테스트룸")
                        .description("단일 스터디룸 소속 검증")
                        .capacity(5)
                        .build()
        );
    }

    @Test
    @DisplayName("동일 회원은 서로 다른 두 방에 가입할 수 없다")
    void sameMember_cannotJoinTwoRooms() {
        // given
        Member member = createMember();

        StudyRoom roomA = createRoom(member);
        StudyRoom roomB = createRoom(member);

        roomMemberRepository.saveAndFlush(
                StudyRoomMember.builder()
                        .room(roomA)
                        .member(member)
                        .build()
        );

        // when & then
        // JPA 예외로 영속성 컨텍스트가 오염되지 않도록
        // 두 번째 INSERT는 JdbcTemplate으로 실행한다.
        assertThatThrownBy(() ->
                jdbcTemplate.update(
                        """
                        INSERT INTO study_room_members
                            (room_id, member_id)
                        VALUES (?, ?)
                        """,
                        roomB.getId(),
                        member.getId()
                )
        ).isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(
                        "uk_study_room_members_member"
                );

        assertThat(
                roomMemberRepository.existsByRoomIdAndMemberId(
                        roomA.getId(),
                        member.getId()
                )
        ).isTrue();

        assertThat(
                roomMemberRepository.existsByRoomIdAndMemberId(
                        roomB.getId(),
                        member.getId()
                )
        ).isFalse();
    }

    @Test
    @DisplayName("서로 다른 회원은 같은 방에 가입할 수 있다")
    void differentMembers_canJoinSameRoom() {
        // given
        Member memberA = createMember();
        Member memberB = createMember();

        StudyRoom room = createRoom(memberA);

        // when
        roomMemberRepository.saveAndFlush(
                StudyRoomMember.builder()
                        .room(room)
                        .member(memberA)
                        .build()
        );

        roomMemberRepository.saveAndFlush(
                StudyRoomMember.builder()
                        .room(room)
                        .member(memberB)
                        .build()
        );

        // then
        assertThat(roomMemberRepository.countByRoomId(
                room.getId()
        )).isEqualTo(2L);
    }
}
