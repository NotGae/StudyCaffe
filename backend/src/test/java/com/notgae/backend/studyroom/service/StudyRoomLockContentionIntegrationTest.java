package com.notgae.backend.studyroom.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.reset;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoomBan;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomPasswordChangeRequest;
import com.notgae.backend.studyroom.dto.StudyRoomVisibilityChangeRequest;
import com.notgae.backend.studyroom.repository.StudyRoomBanRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import org.junit.jupiter.api.AfterEach;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * POST-01 PostgreSQL lock-contention reproduction and concurrency invariant tests.
 *
 * <p>Uses CountDownLatch (never wall-clock timing alone) to deterministically prove
 * that Redis I/O and BCrypt hashing do not hold StudyRoom FOR UPDATE row locks,
 * while preserving all security and concurrency invariants under concurrent mutations.
 */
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
@Import(StudyRoomLockContentionIntegrationTest.TestCacheConfig.class)
class StudyRoomLockContentionIntegrationTest {

    private static final String INITIAL_PASSWORD = "MyRoom2026!";
    private static final String NEW_PASSWORD = "NewRoom2026!";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("studyroom_lock_test")
            .withUsername("test")
            .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {
        @Bean
        @Primary
        CacheManager lockTestCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired StudyRoomService studyRoomService;
    @Autowired StudyRoomRepository roomRepository;
    @Autowired StudyRoomMemberRepository roomMemberRepository;
    @Autowired StudyRoomBanRepository banRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired TransactionTemplate transactionTemplate;

    @MockitoBean RoomJoinAttemptLimiter joinAttemptLimiter;
    @MockitoSpyBean PasswordEncoder passwordEncoder;

    private UUID ownerId;
    private UUID memberAId;
    private UUID memberBId;
    private Long privateRoomId;

    @BeforeEach
    void setUp() {
        reset(joinAttemptLimiter, passwordEncoder);
        doNothing().when(joinAttemptLimiter).acquire(any(UUID.class), anyLong());

        String suffix = UUID.randomUUID().toString();
        ownerId = createMember("lock-owner-" + suffix);
        memberAId = createMember("lock-a-" + suffix);
        memberBId = createMember("lock-b-" + suffix);

        privateRoomId = studyRoomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "비공개 잠금 테스트",
                        "POST-01 검증",
                        5,
                        StudyRoomVisibility.PRIVATE,
                        INITIAL_PASSWORD
                )
        ).id();
    }

    @AfterEach
    void tearDown() {
        reset(joinAttemptLimiter, passwordEncoder);
    }

    private UUID createMember(String tag) {
        return memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        tag + "@test.local",
                        tag,
                        null,
                        OAuthProvider.GOOGLE,
                        tag
                )
        ).getId();
    }

    // =========================================================================
    // 1. Redis delay during private room join must NOT block another member
    // =========================================================================

    @Test
    void join_redisDelayForMemberA_doesNotHoldRoomLockAgainstMemberB() throws Exception {
        CountDownLatch memberAInRedis = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);

        doAnswer(invocation -> {
            memberAInRedis.countDown();
            assertThat(releaseMemberA.await(15, TimeUnit.SECONDS)).isTrue();
            return null;
        }).when(joinAttemptLimiter).acquire(eq(memberAId), eq(privateRoomId));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> futureA = executor.submit(() ->
                    studyRoomService.join(privateRoomId, memberAId, INITIAL_PASSWORD)
            );
            assertThat(memberAInRedis.await(10, TimeUnit.SECONDS))
                    .as("Member A must enter Redis rate limiter")
                    .isTrue();

            // Member B joins the SAME room while Member A is blocked in Redis
            Future<?> futureB = executor.submit(() ->
                    studyRoomService.join(privateRoomId, memberBId, INITIAL_PASSWORD)
            );

            // Member B MUST finish BEFORE Member A is released from Redis
            futureB.get(5, TimeUnit.SECONDS);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberBId))
                    .isTrue();

            releaseMemberA.countDown();
            futureA.get(10, TimeUnit.SECONDS);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberAId))
                    .isTrue();
            assertThat(roomMemberRepository.countByRoomId(privateRoomId)).isEqualTo(3L);
        } finally {
            releaseMemberA.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    // =========================================================================
    // 2. BCrypt delay during private room join must NOT block another member
    // =========================================================================

    @Test
    void join_bcryptDelayForMemberA_doesNotHoldRoomLockAgainstMemberB() throws Exception {
        CountDownLatch memberAInBcrypt = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);

        doAnswer(invocation -> {
            CharSequence raw = invocation.getArgument(0);
            if ("WrongSlowPass2026!".contentEquals(raw)) {
                memberAInBcrypt.countDown();
                assertThat(releaseMemberA.await(15, TimeUnit.SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(any(CharSequence.class), anyString());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> futureA = executor.submit(() ->
                    assertThatThrownBy(() ->
                            studyRoomService.join(privateRoomId, memberAId, "WrongSlowPass2026!")
                    ).isInstanceOfSatisfying(ResponseStatusException.class,
                            ex -> assertThat(ex.getStatusCode().value()).isEqualTo(403))
            );
            assertThat(memberAInBcrypt.await(10, TimeUnit.SECONDS))
                    .as("Member A must enter BCrypt verification")
                    .isTrue();

            // Member B joins the SAME room while Member A is stuck in BCrypt
            Future<?> futureB = executor.submit(() ->
                    studyRoomService.join(privateRoomId, memberBId, INITIAL_PASSWORD)
            );
            futureB.get(5, TimeUnit.SECONDS);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberBId))
                    .isTrue();

            releaseMemberA.countDown();
            futureA.get(10, TimeUnit.SECONDS);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberAId))
                    .isFalse();
        } finally {
            releaseMemberA.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    // =========================================================================
    // 3. Owner changePassword BCrypt delay must NOT block concurrent join
    // =========================================================================

    @Test
    void changePassword_bcryptDelay_doesNotHoldRoomLockAgainstMemberJoin() throws Exception {
        CountDownLatch ownerInBcrypt = new CountDownLatch(1);
        CountDownLatch releaseOwner = new CountDownLatch(1);

        doAnswer(invocation -> {
            CharSequence raw = invocation.getArgument(0);
            if (NEW_PASSWORD.contentEquals(raw)) {
                ownerInBcrypt.countDown();
                assertThat(releaseOwner.await(15, TimeUnit.SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(passwordEncoder).encode(any(CharSequence.class));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> ownerFuture = executor.submit(() ->
                    studyRoomService.changePassword(
                            privateRoomId,
                            ownerId,
                            new StudyRoomPasswordChangeRequest(NEW_PASSWORD)
                    )
            );
            assertThat(ownerInBcrypt.await(10, TimeUnit.SECONDS))
                    .as("Owner must enter BCrypt encode")
                    .isTrue();

            // Member B joins with current password while owner is still hashing new password
            Future<?> memberFuture = executor.submit(() ->
                    studyRoomService.join(privateRoomId, memberBId, INITIAL_PASSWORD)
            );
            memberFuture.get(5, TimeUnit.SECONDS);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberBId))
                    .isTrue();

            releaseOwner.countDown();
            ownerFuture.get(10, TimeUnit.SECONDS);
        } finally {
            releaseOwner.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    // =========================================================================
    // 4. Password changed while memberA is verifying old password -> REJECTED
    // =========================================================================

    @Test
    void join_passwordChangedMidVerification_rejectsOldPassword() throws Exception {
        CountDownLatch memberAEnteredMatches = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);
        AtomicBoolean pausedOnce = new AtomicBoolean(false);

        doAnswer(invocation -> {
            if (pausedOnce.compareAndSet(false, true)) {
                memberAEnteredMatches.countDown();
                assertThat(releaseMemberA.await(15, TimeUnit.SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(eq(INITIAL_PASSWORD), anyString());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> futureA = executor.submit(() ->
                    assertThatThrownBy(() ->
                            studyRoomService.join(privateRoomId, memberAId, INITIAL_PASSWORD)
                    ).isInstanceOfSatisfying(ResponseStatusException.class,
                            ex -> assertThat(ex.getStatusCode().value()).isEqualTo(403))
            );
            assertThat(memberAEnteredMatches.await(10, TimeUnit.SECONDS)).isTrue();

            // Owner changes password while memberA is verifying old password
            studyRoomService.changePassword(
                    privateRoomId,
                    ownerId,
                    new StudyRoomPasswordChangeRequest(NEW_PASSWORD)
            );

            releaseMemberA.countDown();
            futureA.get(10, TimeUnit.SECONDS);

            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberAId))
                    .isFalse();
        } finally {
            releaseMemberA.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    // =========================================================================
    // 5. Room banned / closed / capacity filled mid-join -> REJECTED
    // =========================================================================

    @Test
    void join_bannedMidVerification_rejectsJoin() throws Exception {
        CountDownLatch memberAInMatches = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);

        doAnswer(invocation -> {
            memberAInMatches.countDown();
            assertThat(releaseMemberA.await(15, TimeUnit.SECONDS)).isTrue();
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(eq(INITIAL_PASSWORD), anyString());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> futureA = executor.submit(() ->
                    assertThatThrownBy(() ->
                            studyRoomService.join(privateRoomId, memberAId, INITIAL_PASSWORD)
                    ).isInstanceOfSatisfying(ResponseStatusException.class,
                            ex -> assertThat(ex.getStatusCode().value()).isEqualTo(403))
            );
            assertThat(memberAInMatches.await(10, TimeUnit.SECONDS)).isTrue();

            // Ban memberA while memberA is verifying password
            transactionTemplate.executeWithoutResult(status -> {
                var room = roomRepository.findById(privateRoomId).orElseThrow();
                var memberA = memberRepository.findById(memberAId).orElseThrow();
                var owner = memberRepository.findById(ownerId).orElseThrow();
                banRepository.saveAndFlush(StudyRoomBan.of(room, memberA, owner));
            });

            releaseMemberA.countDown();
            futureA.get(10, TimeUnit.SECONDS);

            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberAId))
                    .isFalse();
        } finally {
            releaseMemberA.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void join_roomClosedMidVerification_rejectsJoin() throws Exception {
        CountDownLatch memberAInMatches = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);

        doAnswer(invocation -> {
            memberAInMatches.countDown();
            assertThat(releaseMemberA.await(15, TimeUnit.SECONDS)).isTrue();
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(eq(INITIAL_PASSWORD), anyString());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> futureA = executor.submit(() ->
                    assertThatThrownBy(() ->
                            studyRoomService.join(privateRoomId, memberAId, INITIAL_PASSWORD)
                    ).isInstanceOfSatisfying(BusinessException.class,
                            ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROOM_NOT_ACTIVE))
            );
            assertThat(memberAInMatches.await(10, TimeUnit.SECONDS)).isTrue();

            studyRoomService.close(privateRoomId, ownerId);

            releaseMemberA.countDown();
            futureA.get(10, TimeUnit.SECONDS);

            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberAId))
                    .isFalse();
        } finally {
            releaseMemberA.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void join_capacityFilledMidVerification_rejectsWithRoomFull() throws Exception {
        String suffix = UUID.randomUUID().toString();
        UUID owner2 = createMember("cap-owner-" + suffix);
        Long cap2RoomId = studyRoomService.create(
                owner2,
                new StudyRoomCreateRequest(
                        "정원 2명 비공개방",
                        "정원 경합",
                        2,
                        StudyRoomVisibility.PRIVATE,
                        INITIAL_PASSWORD
                )
        ).id();

        CountDownLatch memberAInMatches = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);
        AtomicBoolean pausedOnce = new AtomicBoolean(false);

        doAnswer(invocation -> {
            if (pausedOnce.compareAndSet(false, true)) {
                memberAInMatches.countDown();
                assertThat(releaseMemberA.await(15, TimeUnit.SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(eq(INITIAL_PASSWORD), anyString());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> futureA = executor.submit(() ->
                    assertThatThrownBy(() ->
                            studyRoomService.join(cap2RoomId, memberAId, INITIAL_PASSWORD)
                    ).isInstanceOfSatisfying(BusinessException.class,
                            ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROOM_FULL))
            );
            assertThat(memberAInMatches.await(10, TimeUnit.SECONDS)).isTrue();

            // Member B takes the last slot while Member A is verifying password
            studyRoomService.join(cap2RoomId, memberBId, INITIAL_PASSWORD);
            assertThat(roomMemberRepository.countByRoomId(cap2RoomId)).isEqualTo(2L);

            releaseMemberA.countDown();
            futureA.get(10, TimeUnit.SECONDS);

            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(cap2RoomId, memberAId))
                    .isFalse();
            assertThat(roomMemberRepository.countByRoomId(cap2RoomId)).isEqualTo(2L);
        } finally {
            releaseMemberA.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    // =========================================================================
    // 6. Same member concurrently joining two different private rooms
    // =========================================================================

    @Test
    void join_sameMemberTwoDifferentPrivateRooms_onlyOneSucceeds() throws Exception {
        String suffix = UUID.randomUUID().toString();
        UUID owner2 = createMember("two-owner-" + suffix);
        Long secondPrivateRoomId = studyRoomService.create(
                owner2,
                new StudyRoomCreateRequest(
                        "두 번째 비공개방",
                        "동일 회원 동시 가입",
                        5,
                        StudyRoomVisibility.PRIVATE,
                        INITIAL_PASSWORD
                )
        ).id();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<String> r1 = executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                try {
                    studyRoomService.join(privateRoomId, memberAId, INITIAL_PASSWORD);
                    return "SUCCESS";
                } catch (BusinessException ex) {
                    return ex.getErrorCode().name();
                }
            });
            Future<String> r2 = executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                try {
                    studyRoomService.join(secondPrivateRoomId, memberAId, INITIAL_PASSWORD);
                    return "SUCCESS";
                } catch (BusinessException ex) {
                    return ex.getErrorCode().name();
                }
            });

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(List.of(r1.get(15, TimeUnit.SECONDS), r2.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("SUCCESS", ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM.name());

            boolean inFirst = roomMemberRepository.existsByRoomIdAndMemberId(privateRoomId, memberAId);
            boolean inSecond = roomMemberRepository.existsByRoomIdAndMemberId(secondPrivateRoomId, memberAId);
            assertThat(inFirst ^ inSecond).isTrue();
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    // =========================================================================
    // 7. Visibility changed PUBLIC -> PRIVATE & PRIVATE -> PUBLIC concurrency
    // =========================================================================

    @Test
    void changeVisibility_publicToPrivate_bcryptDelay_doesNotHoldRoomLockAgainstJoin() throws Exception {
        String suffix = UUID.randomUUID().toString();
        UUID owner2 = createMember("vis-owner-" + suffix);
        Long publicRoomId = studyRoomService.create(
                owner2,
                new StudyRoomCreateRequest("공개방 전환", "POST-01", 5)
        ).id();

        CountDownLatch ownerInBcrypt = new CountDownLatch(1);
        CountDownLatch releaseOwner = new CountDownLatch(1);

        doAnswer(invocation -> {
            CharSequence raw = invocation.getArgument(0);
            if (NEW_PASSWORD.contentEquals(raw)) {
                ownerInBcrypt.countDown();
                assertThat(releaseOwner.await(15, TimeUnit.SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(passwordEncoder).encode(any(CharSequence.class));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> ownerFuture = executor.submit(() ->
                    studyRoomService.changeVisibility(
                            publicRoomId,
                            owner2,
                            new StudyRoomVisibilityChangeRequest(StudyRoomVisibility.PRIVATE, NEW_PASSWORD)
                    )
            );
            assertThat(ownerInBcrypt.await(10, TimeUnit.SECONDS)).isTrue();

            // Member B joins PUBLIC room while owner is still hashing password for PRIVATE switch
            Future<?> joinFuture = executor.submit(() ->
                    studyRoomService.join(publicRoomId, memberBId)
            );
            joinFuture.get(5, TimeUnit.SECONDS);
            assertThat(roomMemberRepository.existsByRoomIdAndMemberId(publicRoomId, memberBId))
                    .isTrue();

            releaseOwner.countDown();
            ownerFuture.get(10, TimeUnit.SECONDS);

            // After switch commits, memberA without password must be rejected with 403
            assertThatThrownBy(() -> studyRoomService.join(publicRoomId, memberAId, null))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            ex -> assertThat(ex.getStatusCode().value()).isEqualTo(403));
        } finally {
            releaseOwner.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }
}
