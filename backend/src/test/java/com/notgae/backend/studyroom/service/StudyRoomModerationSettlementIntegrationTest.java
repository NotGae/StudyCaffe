package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import com.notgae.backend.studysession.service.StudySessionStatisticsService;
import com.notgae.backend.studysession.service.StudySessionService;
import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.support.TransactionTemplate;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.security.oauth2.client.registration.google.client-id=test-google-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
        "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
        "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
})
@Import(StudyRoomModerationSettlementIntegrationTest.Config.class)
class StudyRoomModerationSettlementIntegrationTest {
    // KST 2026-10-17 00:01:00. A 120-second interval crosses midnight.
    private static final Instant NOW = Instant.parse("2026-10-16T15:01:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("moderation_settlement_test")
            .withUsername("test").withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {
        @Bean @Primary Clock testClock() { return Clock.fixed(NOW, ZoneOffset.UTC); }
        @Bean @Primary CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired MemberRepository members;
    @Autowired StudyRoomRepository rooms;
    @Autowired StudyRoomMemberRepository memberships;
    @Autowired StudySessionRepository sessions;
    @Autowired StudySessionSegmentRepository segments;
    @Autowired StudyRoomModerationService moderation;
    @Autowired StudySessionStatisticsService statistics;
    @Autowired StudySessionService studyService;
    @Autowired TransactionTemplate transactions;

    // Committed fixtures and independent service transactions verify persisted results.
    @ParameterizedTest
    @CsvSource({"false,30,false,30", "true,30,false,30",
            "false,120,false,60", "true,120,false,60",
            "false,30,true,30", "true,30,true,30"})
    void evictionPreservesSegmentsAndStatistics(boolean ban, long seconds,
                                                boolean paused, long todaySeconds) {
        Member owner = member("owner");
        Member target = member("target");
        StudyRoom room = rooms.saveAndFlush(StudyRoom.builder().owner(owner)
                .name("settlement").description("moderation settlement test").capacity(2).build());
        memberships.saveAndFlush(StudyRoomMember.builder().room(room).member(target).build());
        Instant start = NOW.minusSeconds(seconds);
        StudySession session = StudySession.builder().member(target).room(room).now(start).build();
        if (paused) session.pause(NOW);
        sessions.saveAndFlush(session);
        if (paused) segments.saveAndFlush(StudySessionSegment.of(session, start, NOW));

        if (ban) moderation.ban(room.getId(), owner.getId(), target.getId());
        else moderation.kick(room.getId(), owner.getId(), target.getId());

        assertThat(sessions.findById(session.getId()).orElseThrow().getStatus())
                .isEqualTo(StudySessionStatus.COMPLETED);
        assertThat(sessions.findById(session.getId()).orElseThrow().getAccumulatedSeconds())
                .isEqualTo(seconds);
        assertThat(memberships.existsByRoomIdAndMemberId(room.getId(), target.getId())).isFalse();
        assertThat(statistics.getToday(target.getId()).totalStudySeconds()).isEqualTo(todaySeconds);
        assertThat(statistics.getThisWeek(target.getId()).totalStudySeconds()).isEqualTo(seconds);
        assertThat(statistics.getThisMonth(target.getId()).totalStudySeconds()).isEqualTo(seconds);
        assertThat(segments.findAll().stream()
                .filter(segment -> segment.getSession().getId().equals(session.getId())).count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rollbackRestoresSessionMembershipAndSegments(boolean ban) {
        Fixture f = fixture();
        transactions.executeWithoutResult(tx -> {
            if (ban) moderation.ban(f.roomId(), f.ownerId(), f.memberId());
            else moderation.kick(f.roomId(), f.ownerId(), f.memberId());
            assertThat(segmentCount(f.sessionId())).isEqualTo(1);
            tx.setRollbackOnly();
        });
        assertThat(sessions.findById(f.sessionId()).orElseThrow().getStatus())
                .isEqualTo(StudySessionStatus.STUDYING);
        assertThat(memberships.existsByRoomIdAndMemberId(f.roomId(), f.memberId())).isTrue();
        assertThat(segmentCount(f.sessionId())).isZero();
        assertThat(statistics.getToday(f.memberId()).totalStudySeconds()).isEqualTo(30);
    }

    @ParameterizedTest
    @CsvSource({"false,false", "false,true", "true,false", "true,true"})
    void concurrentEvictionAndPauseOrFinishSettleExactlyOnce(boolean ban, boolean finish) throws Exception {
        Fixture f = fixture();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            Future<?> eviction = pool.submit(() -> {
                ready.countDown();
                await(go);
                if (ban) moderation.ban(f.roomId(), f.ownerId(), f.memberId());
                else moderation.kick(f.roomId(), f.ownerId(), f.memberId());
            });
            Future<?> sessionChange = pool.submit(() -> {
                ready.countDown();
                await(go);
                try {
                    if (finish) studyService.finish(f.sessionId(), f.memberId());
                    else studyService.pause(f.sessionId(), f.memberId());
                } catch (BusinessException ex) {
                    // Eviction may acquire the member lock first and finish the session.
                    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.SESSION_INVALID_STATE);
                }
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown();
            eviction.get(30, TimeUnit.SECONDS);
            sessionChange.get(30, TimeUnit.SECONDS);
            assertThat(sessions.findById(f.sessionId()).orElseThrow().getStatus())
                    .isEqualTo(StudySessionStatus.COMPLETED);
            assertThat(segmentCount(f.sessionId())).isEqualTo(1);
            assertThat(statistics.getToday(f.memberId()).totalStudySeconds()).isEqualTo(30);
            assertThat(memberships.existsByRoomIdAndMemberId(f.roomId(), f.memberId())).isFalse();
        } finally {
            go.countDown();
            pool.shutdownNow();
            assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) throw new AssertionError("start barrier timed out");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    private long segmentCount(Long sessionId) {
        return segments.findAll().stream().filter(s -> s.getSession().getId().equals(sessionId)).count();
    }

    private Fixture fixture() {
        Member owner = member("owner");
        Member target = member("target");
        StudyRoom room = rooms.saveAndFlush(StudyRoom.builder().owner(owner)
                .name("settlement").capacity(2).build());
        memberships.saveAndFlush(StudyRoomMember.builder().room(room).member(target).build());
        StudySession session = sessions.saveAndFlush(StudySession.builder().member(target)
                .room(room).now(NOW.minusSeconds(30)).build());
        return new Fixture(owner.getId(), target.getId(), room.getId(), session.getId());
    }

    private record Fixture(UUID ownerId, UUID memberId, Long roomId, Long sessionId) {}

    private Member member(String role) {
        String id = UUID.randomUUID().toString();
        return members.saveAndFlush(Member.createOAuthMember(id + "@test.local", role,
                null, OAuthProvider.GOOGLE, id));
    }
}
