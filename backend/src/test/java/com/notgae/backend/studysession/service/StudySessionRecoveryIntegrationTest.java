
package com.notgae.backend.studysession.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.StudySessionResponse;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;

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
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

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
@Import(StudySessionRecoveryIntegrationTest.TestConfig.class)
class StudySessionRecoveryIntegrationTest {

    private static final Instant BASE =
            Instant.parse("2026-10-16T01:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("session_recovery_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        AdjustableClock recoveryTestClock() {
            return new AdjustableClock(BASE, ZoneOffset.UTC);
        }

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    // 시간을 직접 변경할 수 있는 테스트용 Clock
    static class AdjustableClock extends Clock {

        private final AtomicReference<Instant> current;
        private final ZoneId zone;

        AdjustableClock(Instant initial, ZoneId zone) {
            this(new AtomicReference<>(initial), zone);
        }

        private AdjustableClock(
                AtomicReference<Instant> current,
                ZoneId zone
        ) {
            this.current = current;
            this.zone = zone;
        }

        void set(Instant instant) {
            current.set(instant);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new AdjustableClock(current, zone);
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }

    @Autowired
    private AdjustableClock clock;

    @Autowired
    private StudySessionService studySessionService;

    @Autowired
    private StudySessionStatisticsService statisticsService;

    @Autowired
    private StudySessionRepository sessionRepository;

    @Autowired
    private StudySessionSegmentRepository segmentRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private StudyRoomRepository roomRepository;

    @Autowired
    private StudyRoomMemberRepository roomMemberRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private UUID memberId;
    private Long roomId;

    @BeforeEach
    void setUp() {
        clock.set(BASE);

        transactionTemplate.executeWithoutResult(tx -> {

            String suffix = UUID.randomUUID().toString();

            Member member = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "recovery-" + suffix + "@test.local",
                            "복구 테스트 회원",
                            null,
                            OAuthProvider.GOOGLE,
                            "recovery-" + suffix
                    )
            );

            StudyRoom room = roomRepository.saveAndFlush(
                    StudyRoom.builder()
                            .owner(member)
                            .name("타이머 복구 테스트룸")
                            .description("Recovery integration test")
                            .capacity(2)
                            .build()
            );

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(room)
                            .member(member)
                            .build()
            );

            memberId = member.getId();
            roomId = room.getId();
        });
    }

    @Test
    void studying_restoresElapsedTime() {
        // given: 10:00 공부 시작
        StudySessionResponse started =
                studySessionService.start(roomId, memberId);

        // 서버 시간이 10:30으로 변경된 상황
        clock.set(BASE.plusSeconds(1800));

        // when: 새로운 트랜잭션에서 활성 세션 재조회
        StudySessionResponse restored =
                studySessionService.getActive(memberId);

        // then
        assertThat(restored.id()).isEqualTo(started.id());

        assertThat(restored.status())
                .isEqualTo(StudySessionStatus.STUDYING);

        assertThat(restored.accumulatedSeconds()).isZero();

        assertThat(restored.currentStudySeconds())
                .isEqualTo(1800L);

        assertThat(restored.lastResumedAt())
                .isEqualTo(BASE);

        // DB 저장 상태도 그대로 유지되어야 한다
        var persisted = sessionRepository
                .findById(started.id())
                .orElseThrow();

        assertThat(persisted.getStatus())
                .isEqualTo(StudySessionStatus.STUDYING);

        assertThat(persisted.getAccumulatedSeconds())
                .isZero();

        // 아직 일시정지/종료 전이므로 Segment 없음
        assertThat(segmentRepository.findBySessionId(started.id()))
                .isEmpty();

        // 진행 중인 시간은 통계에도 반영
        assertThat(statisticsService.getToday(memberId)
                .totalStudySeconds()).isEqualTo(1800L);
    }

    @Test
    void paused_restoresAccumulatedTime() {
        // given: 10:00 시작
        StudySessionResponse started =
                studySessionService.start(roomId, memberId);

        // 10:10 일시정지
        clock.set(BASE.plusSeconds(600));

        studySessionService.pause(started.id(), memberId);

        // 11:00까지 시간이 흘렀다고 가정
        clock.set(BASE.plusSeconds(3600));

        // when
        StudySessionResponse restored =
                studySessionService.getActive(memberId);

        // then
        assertThat(restored.status())
                .isEqualTo(StudySessionStatus.PAUSED);

        assertThat(restored.accumulatedSeconds())
                .isEqualTo(600L);

        assertThat(restored.currentStudySeconds())
                .isEqualTo(600L);

        assertThat(restored.lastResumedAt()).isNull();

        // 이미 저장된 Segment는 1개
        assertThat(segmentRepository.findBySessionId(started.id()))
                .hasSize(1);

        // 일시정지 중 시간이 더 흘러도 증가하지 않음
        clock.set(BASE.plusSeconds(7200));

        assertThat(studySessionService.getActive(memberId)
                .currentStudySeconds()).isEqualTo(600L);

        assertThat(statisticsService.getToday(memberId)
                .totalStudySeconds()).isEqualTo(600L);
    }

    @Test
    void completed_remainsCompletedAfterReload() {
        // given
        StudySessionResponse started =
                studySessionService.start(roomId, memberId);

        // 10:10 일시정지 (600초 공부)
        clock.set(BASE.plusSeconds(600));
        studySessionService.pause(started.id(), memberId);

        // 10:15 재개
        clock.set(BASE.plusSeconds(900));
        studySessionService.resume(started.id(), memberId);

        // 10:20 종료 (300초 추가)
        clock.set(BASE.plusSeconds(1200));
        studySessionService.finish(started.id(), memberId);

        // 이후 시간이 흘러도 완료 상태 유지
        clock.set(BASE.plusSeconds(3600));

        // 활성 세션은 존재하지 않아야 한다
        assertThatThrownBy(() ->
                studySessionService.getActive(memberId)
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.SESSION_NOT_FOUND)
        );

        // 완료된 공부 기록 조회
        var history = studySessionService.getCompleted(
                memberId,
                PageRequest.of(0, 20)
        );

        assertThat(history.getTotalElements()).isEqualTo(1);

        StudySessionResponse completed =
                history.getContent().getFirst();

        assertThat(completed.id()).isEqualTo(started.id());

        assertThat(completed.status())
                .isEqualTo(StudySessionStatus.COMPLETED);

        assertThat(completed.accumulatedSeconds())
                .isEqualTo(900L);

        assertThat(completed.currentStudySeconds())
                .isEqualTo(900L);

        // 10분 + 5분 = Segment 2개
        assertThat(segmentRepository.findBySessionId(started.id()))
                .hasSize(2);

        // 통계 합계도 일치
        assertThat(statisticsService.getToday(memberId)
                .totalStudySeconds()).isEqualTo(900L);
    }
}
