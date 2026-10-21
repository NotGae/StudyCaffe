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
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import jakarta.persistence.EntityManager;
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
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
@Import(StudySessionConcurrencyIntegrationTest.TestCacheConfig.class)
class StudySessionConcurrencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("study_session_test")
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

    @Autowired private StudySessionService studySessionService;
    @Autowired private StudySessionRepository sessionRepository;
    @Autowired private MemberRepository memberRepository;
    @Autowired private StudyRoomRepository roomRepository;
    @Autowired private StudyRoomMemberRepository roomMemberRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private StudySessionSegmentRepository segmentRepository;

    private UUID memberId;
    private Long roomId;

    @BeforeEach
    void createFixture() {
        // Do not annotate this test class with @Transactional:
        // worker threads must see fully committed fixture rows.
        transactionTemplate.executeWithoutResult(tx -> {
            String suffix = UUID.randomUUID().toString();
            Member member = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "session-" + suffix + "@test.local",
                            "테스트 회원", null,
                            OAuthProvider.GOOGLE, "session-" + suffix
                    )
            );
            StudyRoom room = roomRepository.saveAndFlush(
                    StudyRoom.builder()
                            .owner(member)
                            .name("동시성 테스트 스터디룸")
                            .description("Testcontainers PostgreSQL")
                            .capacity(2)
                            .build()
            );
            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder().room(room).member(member).build()
            );
            memberId = member.getId();
            roomId = room.getId();
        });
    }

    private enum StartOutcome { SUCCESS, ALREADY_ACTIVE }

    @Test
    void simultaneousStart_createsOnlyOneActiveSession() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            Callable<StartOutcome> start = () -> {
                ready.countDown();
                if (!go.await(10, TimeUnit.SECONDS)) {
                    throw new AssertionError("시작 신호 대기 시간 초과");
                }
                try {
                    studySessionService.start(roomId, memberId);
                    return StartOutcome.SUCCESS;
                } catch (BusinessException ex) {
                    if (ex.getErrorCode() == ErrorCode.SESSION_ALREADY_ACTIVE) {
                        return StartOutcome.ALREADY_ACTIVE;
                    }
                    throw ex;
                }
            };
            Future<StartOutcome> a = pool.submit(start);
            Future<StartOutcome> b = pool.submit(start);
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown();

            assertThat(List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(StartOutcome.SUCCESS, StartOutcome.ALREADY_ACTIVE);

            // One active session for this member, verified against the real database.
            assertThat(sessionRepository.findByMemberIdAndStatusIn(
                    memberId, List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED)
            )).isPresent();
        } finally {
            go.countDown();
            pool.shutdownNow();
            assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void concurrentPauseAndFinish_onlyOneVersionedUpdateCommits() throws Exception {
        Long sessionId = transactionTemplate.execute(tx -> {
            StudySession session = StudySession.builder()
                    .member(memberRepository.getReferenceById(memberId))
                    .room(roomRepository.getReferenceById(roomId))
                    .now(Instant.parse("2026-10-15T09:00:00Z"))
                    .build();
            return sessionRepository.saveAndFlush(session).getId();
        });

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch loaded = new CountDownLatch(2);
        CountDownLatch commit = new CountDownLatch(1);
        try {
            Callable<Boolean> pause = () -> updateSimultaneously(
                    sessionId, loaded, commit, true
            );
            Callable<Boolean> finish = () -> updateSimultaneously(
                    sessionId, loaded, commit, false
            );
            Future<Boolean> a = pool.submit(pause);
            Future<Boolean> b = pool.submit(finish);
            assertThat(loaded.await(10, TimeUnit.SECONDS)).isTrue();
            commit.countDown();

            boolean pauseSucceeded = a.get(20, TimeUnit.SECONDS);
            boolean finishSucceeded = b.get(20, TimeUnit.SECONDS);
            assertThat(pauseSucceeded).isNotEqualTo(finishSucceeded);

            StudySession saved = sessionRepository.findById(sessionId).orElseThrow();
            assertThat(saved.getStatus()).isIn(
                    StudySessionStatus.PAUSED, StudySessionStatus.COMPLETED
            );
            assertThat(saved.getVersion()).isEqualTo(1L);
            assertThat(saved.getAccumulatedSeconds()).isEqualTo(60L);
        } finally {
            commit.countDown();
            pool.shutdownNow();
            assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    private boolean updateSimultaneously(Long sessionId,
                                         CountDownLatch loaded,
                                         CountDownLatch commit,
                                         boolean pause) throws Exception {
        try {
            transactionTemplate.executeWithoutResult(tx -> {
                StudySession session = sessionRepository.findById(sessionId).orElseThrow();
                loaded.countDown();
                try {
                    if (!commit.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("동시 변경 신호 대기 시간 초과");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
                Instant at = Instant.parse("2026-10-15T09:01:00Z");
                if (pause) {
                    session.pause(at);
                } else {
                    session.finish(at);
                }
                entityManager.flush(); // detects @Version conflicts within this tx
            });
            return true;
        } catch (RuntimeException ex) {
            if (containsOptimisticLockFailure(ex)) {
                return false;
            }
            throw ex; // never hide unexpected failures
        }
    }

    @Test
    void concurrentPauseAndFinish_segmentsRemainConsistent()
            throws Exception {

        // given - 2분 전에 시작한 세션
        Instant startedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS)
                .minusSeconds(120);

        Long sessionId = transactionTemplate.execute(tx -> {
            StudySession session = StudySession.builder()
                    .member(memberRepository.getReferenceById(memberId))
                    .room(roomRepository.getReferenceById(roomId))
                    .now(startedAt)
                    .build();

            return sessionRepository.saveAndFlush(session).getId();
        });

        ExecutorService pool = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        try {
            // Thread A: 일시정지
            Callable<Boolean> pause = () ->
                    executeConcurrentAction(
                            sessionId, true, ready, go
                    );

            // Thread B: 공부 종료
            Callable<Boolean> finish = () ->
                    executeConcurrentAction(
                            sessionId, false, ready, go
                    );

            Future<Boolean> a = pool.submit(pause);
            Future<Boolean> b = pool.submit(finish);

            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            // 두 스레드의 서비스 호출을 동시에 시작
            go.countDown();

            boolean pauseSucceeded = a.get(20, TimeUnit.SECONDS);
            boolean finishSucceeded = b.get(20, TimeUnit.SECONDS);

            // 최소 한 요청은 정상 반영되어야 한다
            assertThat(pauseSucceeded || finishSucceeded)
                    .isTrue();

        } finally {
            go.countDown();
            pool.shutdownNow();

            assertThat(pool.awaitTermination(10, TimeUnit.SECONDS))
                    .isTrue();
        }

        // then - 실제 DB 상태 확인
        StudySession saved =
                sessionRepository.findById(sessionId).orElseThrow();

        List<StudySessionSegment> segments =
                segmentRepository.findBySessionId(sessionId);

        // 공부 구간은 반드시 한 번만 저장되어야 한다
        assertThat(segments).hasSize(1);

        StudySessionSegment segment = segments.get(0);

        assertThat(segment.getStartedAt())
                .isEqualTo(startedAt);

        assertThat(segment.getEndedAt())
                .isAfter(startedAt);

        // 실제 저장된 구간과 누적 공부 시간이 일치해야 한다
        long segmentSeconds = Duration.between(
                segment.getStartedAt(),
                segment.getEndedAt()
        ).getSeconds();

        assertThat(saved.getAccumulatedSeconds())
                .isEqualTo(segmentSeconds);

        // 최종 상태는 PAUSED 또는 COMPLETED
        assertThat(saved.getStatus()).isIn(
                StudySessionStatus.PAUSED,
                StudySessionStatus.COMPLETED
        );
    }


    @Test
    void pause_segmentInsertFailure_rollsBackSession() {

        // given
        Instant startedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS)
                .minusSeconds(120);

        Long sessionId = createDuplicateSegmentFixture(startedAt);

        Long originalVersion = sessionRepository
                .findById(sessionId)
                .orElseThrow()
                .getVersion();

        // when - 같은 시작 시간의 Segment가 INSERT되어 실패
        assertThatThrownBy(() ->
                studySessionService.pause(sessionId, memberId)
        ).satisfies(this::assertSegmentUniqueViolation);

        // then - DB에서 세션을 다시 조회
        StudySession saved = sessionRepository
                .findById(sessionId)
                .orElseThrow();

        // 상태 변경 롤백
        assertThat(saved.getStatus())
                .isEqualTo(StudySessionStatus.STUDYING);

        // 누적 시간 변경 롤백
        assertThat(saved.getAccumulatedSeconds())
                .isZero();

        // 마지막 재개 시간 유지
        assertThat(saved.getLastResumedAt())
                .isEqualTo(startedAt);

        // JPA Version 변경도 롤백
        assertThat(saved.getVersion())
                .isEqualTo(originalVersion);

        // 실패한 INSERT가 남지 않고 기존 Segment만 유지
        List<StudySessionSegment> segments =
                segmentRepository.findBySessionId(sessionId);

        assertThat(segments).hasSize(1);

        assertThat(segments.get(0).getStartedAt())
                .isEqualTo(startedAt);

        assertThat(segments.get(0).getEndedAt())
                .isEqualTo(startedAt.plusSeconds(30));
    }


    @Test
    void finish_segmentInsertFailure_rollsBackSession() {

        // given
        Instant startedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS)
                .minusSeconds(120);

        Long sessionId = createDuplicateSegmentFixture(startedAt);

        Long originalVersion = sessionRepository
                .findById(sessionId)
                .orElseThrow()
                .getVersion();

        // when
        assertThatThrownBy(() ->
                studySessionService.finish(sessionId, memberId)
        ).satisfies(this::assertSegmentUniqueViolation);

        // then
        StudySession saved = sessionRepository
                .findById(sessionId)
                .orElseThrow();

        // COMPLETED로 변경되지 않아야 한다
        assertThat(saved.getStatus())
                .isEqualTo(StudySessionStatus.STUDYING);

        // 누적 공부 시간도 원래 값 유지
        assertThat(saved.getAccumulatedSeconds())
                .isZero();

        // 종료 시간도 기록되지 않아야 한다
        assertThat(saved.getEndedAt()).isNull();

        // 시작 이후의 공부 상태 유지
        assertThat(saved.getLastResumedAt())
                .isEqualTo(startedAt);

        // 버전 변경 취소
        assertThat(saved.getVersion())
                .isEqualTo(originalVersion);

        // Segment는 기존 1개만 존재
        assertThat(segmentRepository.findBySessionId(sessionId))
                .hasSize(1);
    }

    private boolean containsOptimisticLockFailure(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof OptimisticLockingFailureException
                    || cause instanceof jakarta.persistence.OptimisticLockException
                    || cause instanceof org.hibernate.StaleObjectStateException) {
                return true;
            }
        }
        return false;
    }

    private boolean executeConcurrentAction(
            Long sessionId,
            boolean pause,
            CountDownLatch ready,
            CountDownLatch go
    ) throws Exception {

        ready.countDown();

        if (!go.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("시작 신호 대기 시간 초과");
        }

        try {
            if (pause) {
                studySessionService.pause(sessionId, memberId);
            } else {
                studySessionService.finish(sessionId, memberId);
            }

            return true;

        } catch (RuntimeException ex) {

            // 다른 요청이 먼저 완료되어 상태가 변경된 경우
            if (ex instanceof BusinessException businessException
                    && businessException.getErrorCode()
                    == ErrorCode.SESSION_INVALID_STATE) {
                return false;
            }

            // 동일한 엔티티 버전으로 수정해 충돌한 경우
            if (containsOptimisticLockFailure(ex)) {
                return false;
            }

            // 같은 Segment를 동시에 INSERT하여 UNIQUE 충돌
            for (Throwable cause = ex;
                 cause != null;
                 cause = cause.getCause()) {

                if (cause instanceof SQLException sql
                        && "23505".equals(sql.getSQLState())
                        && String.valueOf(sql.getMessage())
                        .contains("uk_study_segment_start")) {
                    return false;
                }
            }

            // 예상하지 못한 예외는 숨기지 않는다
            throw ex;
        }
    }

    private Long createDuplicateSegmentFixture(Instant startedAt) {

        return transactionTemplate.execute(tx -> {

            // STUDYING 상태의 세션 생성
            StudySession session = StudySession.builder()
                    .member(memberRepository.getReferenceById(memberId))
                    .room(roomRepository.getReferenceById(roomId))
                    .now(startedAt)
                    .build();

            sessionRepository.saveAndFlush(session);

            // 중복 INSERT를 유도할 Segment를 미리 저장
            segmentRepository.saveAndFlush(
                    StudySessionSegment.of(
                            session,
                            startedAt,
                            startedAt.plusSeconds(30)
                    )
            );

            return session.getId();
        });
    }


    private void assertSegmentUniqueViolation(Throwable ex) {

        SQLException matched = null;

        for (Throwable cause = ex;
             cause != null;
             cause = cause.getCause()) {

            if (cause instanceof SQLException sql
                    && "23505".equals(sql.getSQLState())) {

                matched = sql;
                break;
            }
        }

        assertThat((Throwable) matched)
                .as("PostgreSQL UNIQUE 제약 위반이어야 한다")
                .isNotNull();

        assertThat(matched.getMessage())
                .contains("uk_study_segment_start");
    }

}
