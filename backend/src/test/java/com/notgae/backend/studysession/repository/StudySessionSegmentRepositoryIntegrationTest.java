
package com.notgae.backend.studysession.repository;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.repository.projection.DailyStudyTimeProjection;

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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.LocalDate;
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
@Import(StudySessionSegmentRepositoryIntegrationTest.TestCacheConfig.class)
class StudySessionSegmentRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("study_stats_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private StudyRoomRepository roomRepository;

    @Autowired
    private StudySessionRepository sessionRepository;

    @Autowired
    private StudySessionSegmentRepository segmentRepository;

    private record Fixture(Member member, StudyRoom room) {}

    private Fixture createFixture() {
        String suffix = UUID.randomUUID().toString();

        Member member = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "precision-" + suffix + "@test.local",
                        "시간 정밀도 테스트",
                        null,
                        OAuthProvider.GOOGLE,
                        "precision-" + suffix
                )
        );

        StudyRoom room = roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(member)
                        .name("정밀도 테스트룸")
                        .description("StudySession 통계 검증")
                        .capacity(2)
                        .build()
        );

        return new Fixture(member, room);
    }

    @Test
    @DisplayName("여러 공부 구간의 초 미만 시간은 중복 누적하지 않는다")
    void sumStudySecondsByDay_matchesAccumulatedSeconds() {
        // given
        Fixture fixture = createFixture();

        Instant start =
                Instant.parse("2026-10-16T01:00:00Z");

        Instant pauseAt = start.plusMillis(1900);
        Instant resumeAt = start.plusSeconds(10);
        Instant finishAt = resumeAt.plusMillis(1900);

        StudySession session = StudySession.builder()
                .member(fixture.member())
                .room(fixture.room())
                .now(start)
                .build();

        session.pause(pauseAt);
        session.resume(resumeAt);
        session.finish(finishAt);

        sessionRepository.saveAndFlush(session);

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(session, start, pauseAt)
        );

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(session, resumeAt, finishAt)
        );

        // when
        LocalDate date = LocalDate.of(2026, 10, 16);

        var results = segmentRepository.sumStudySecondsByDay(
                fixture.member().getId(),
                date,
                date
        );

        // then
        assertThat(session.getAccumulatedSeconds()).isEqualTo(2L);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStudySeconds())
                .isEqualTo(2L);
    }

    @Test
    @DisplayName("자정을 넘기는 짧은 공부 구간도 누적 초를 보존한다")
    void sumStudySecondsByDay_preservesSecondsAcrossMidnight() {
        // given
        Fixture fixture = createFixture();

        // KST: 10/15 23:59:59.500
        Instant start =
                Instant.parse("2026-10-15T14:59:59.500Z");

        // KST: 10/16 00:00:00.800
        Instant end =
                Instant.parse("2026-10-15T15:00:00.800Z");

        StudySession session = StudySession.builder()
                .member(fixture.member())
                .room(fixture.room())
                .now(start)
                .build();

        session.finish(end);
        sessionRepository.saveAndFlush(session);

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(session, start, end)
        );

        // when
        var results = segmentRepository.sumStudySecondsByDay(
                fixture.member().getId(),
                LocalDate.of(2026, 10, 15),
                LocalDate.of(2026, 10, 16)
        );

        // then
        assertThat(session.getAccumulatedSeconds()).isEqualTo(1L);

        assertThat(results).hasSize(2);

        assertThat(results.get(0).getStudySeconds())
                .isZero();

        assertThat(results.get(1).getStudySeconds())
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("자정을 넘기는 공부 시간을 한국 날짜별로 정확히 집계한다")
    void sumStudySecondsByDay_splitsAtMidnight() {

        // given - 테스트 회원
        String suffix = UUID.randomUUID().toString();

        Member member = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "stats-" + suffix + "@test.local",
                        "통계 테스트 회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "stats-" + suffix
                )
        );

        // 테스트 스터디룸
        StudyRoom room = roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(member)
                        .name("통계 테스트 스터디룸")
                        .description("일별 통계 테스트")
                        .capacity(2)
                        .build()
        );

        // 첫 번째 공부
        // KST: 10/15 23:30 ~ 10/16 00:30
        Instant firstStart =
                Instant.parse("2026-10-15T14:30:00Z");

        Instant firstEnd =
                Instant.parse("2026-10-15T15:30:00Z");

        StudySession firstSession = StudySession.builder()
                .member(member)
                .room(room)
                .now(firstStart)
                .build();

        firstSession.finish(firstEnd);
        sessionRepository.saveAndFlush(firstSession);

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(
                        firstSession,
                        firstStart,
                        firstEnd
                )
        );

        // 두 번째 공부
        // KST: 10/16 01:00 ~ 01:10
        Instant secondStart =
                Instant.parse("2026-10-15T16:00:00Z");

        Instant secondEnd =
                Instant.parse("2026-10-15T16:10:00Z");

        StudySession secondSession = StudySession.builder()
                .member(member)
                .room(room)
                .now(secondStart)
                .build();

        secondSession.finish(secondEnd);
        sessionRepository.saveAndFlush(secondSession);

        segmentRepository.saveAndFlush(
                StudySessionSegment.of(
                        secondSession,
                        secondStart,
                        secondEnd
                )
        );

        // when - 3일간의 공부 시간 집계
        List<DailyStudyTimeProjection> results =
                segmentRepository.sumStudySecondsByDay(
                        member.getId(),
                        LocalDate.of(2026, 10, 15),
                        LocalDate.of(2026, 10, 17)
                );

        // then
        assertThat(results).hasSize(3);

        assertThat(results)
                .extracting(DailyStudyTimeProjection::getStudyDate)
                .containsExactly(
                        "2026-10-15",
                        "2026-10-16",
                        "2026-10-17"
                );

        assertThat(results)
                .extracting(DailyStudyTimeProjection::getStudySeconds)
                .containsExactly(
                        1800L,  // 15일: 30분
                        2400L,  // 16일: 40분
                        0L      // 17일: 공부 기록 없음
                );
    }
}
