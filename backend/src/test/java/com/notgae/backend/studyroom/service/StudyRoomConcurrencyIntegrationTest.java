package com.notgae.backend.studyroom.service;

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
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.service.StudySessionService;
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
import org.springframework.transaction.support.TransactionTemplate;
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
import java.util.concurrent.Callable;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                // OAuth2 자동 설정에서 실제 OAuth 클라이언트 비밀키가 필요하지 않도록 설정
                "spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
        }
)
@Import(StudyRoomConcurrencyIntegrationTest.TestCacheConfig.class)
class StudyRoomConcurrencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("studyroom_test")
            .withUsername("test")
            .withPassword("test");

    // Redis 대신 테스트 전용 메모리 캐시를 우선 적용
    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {
        @Bean
        @Primary
        CacheManager concurrencyTestCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired StudyRoomService studyRoomService;
    @Autowired StudyRoomRepository roomRepository;
    @Autowired StudyRoomMemberRepository roomMemberRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired TransactionTemplate transactionTemplate;
    @Autowired StudySessionService studySessionService;
    @Autowired StudySessionRepository sessionRepository;

    private Long roomId;
    private UUID memberAId;
    private UUID memberBId;

    @BeforeEach
    void setUp() {
        // 테스트 메서드에 @Transactional을 붙이지 않는다.
        // 초기 데이터는 먼저 커밋되어야 다른 스레드가 조회할 수 있다.
        transactionTemplate.executeWithoutResult(status -> {
            String suffix = UUID.randomUUID().toString();

            Member owner = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "owner-" + suffix + "@test.local",
                            "방장", null, OAuthProvider.GOOGLE,
                            "owner-" + suffix
                    )
            );
            Member memberA = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "a-" + suffix + "@test.local",
                            "회원A", null, OAuthProvider.GOOGLE,
                            "a-" + suffix
                    )
            );
            Member memberB = memberRepository.saveAndFlush(
                    Member.createOAuthMember(
                            "b-" + suffix + "@test.local",
                            "회원B", null, OAuthProvider.GOOGLE,
                            "b-" + suffix
                    )
            );

            StudyRoom room = roomRepository.saveAndFlush(
                    StudyRoom.builder()
                            .owner(owner)
                            .name("동시 가입 테스트")
                            .description("정원 2명")
                            .capacity(2)
                            .build()
            );

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(room)
                            .member(owner)
                            .build()
            );

            roomId = room.getId();
            memberAId = memberA.getId();
            memberBId = memberB.getId();
        });
    }

    @Test
    void concurrentJoin_doesNotExceedCapacity() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> joinA = () -> attemptJoin(memberAId, ready, start);
        Callable<Boolean> joinB = () -> attemptJoin(memberBId, ready, start);

        try {
            Future<Boolean> resultA = executor.submit(joinA);
            Future<Boolean> resultB = executor.submit(joinB);

            assertTrue(ready.await(10, TimeUnit.SECONDS),
                    "두 가입 요청이 모두 시작 준비를 마쳐야 합니다.");
            start.countDown();

            boolean a = resultA.get(20, TimeUnit.SECONDS);
            boolean b = resultB.get(20, TimeUnit.SECONDS);

            assertThat(Stream.of(a, b).filter(Boolean::booleanValue).count())
                    .isEqualTo(1L);

            // 다른 스레드의 트랜잭션이 모두 종료된 뒤, DB 실제 상태 확인
            assertThat(roomMemberRepository.countByRoomId(roomId))
                    .isEqualTo(2L);

            long newlyJoined = Stream.of(memberAId, memberBId)
                    .filter(id -> roomMemberRepository
                            .existsByRoomIdAndMemberId(roomId, id))
                    .count();
            assertThat(newlyJoined).isEqualTo(1L);
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS),
                    "테스트 작업 스레드가 종료되어야 합니다.");
        }
    }

    @Test
    void concurrentJoinToDifferentRooms_onlyOneSucceeds()
            throws Exception {

        // given
        Long roomBId = createSecondRoom();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            // A방 가입 요청
            Future<JoinResult> resultA = executor.submit(
                    () -> runAfterSignal(
                            ready,
                            start,
                            () -> tryJoin(roomId, memberAId)
                    )
            );

            // B방 가입 요청
            Future<JoinResult> resultB = executor.submit(
                    () -> runAfterSignal(
                            ready,
                            start,
                            () -> tryJoin(roomBId, memberAId)
                    )
            );

            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            start.countDown();

            JoinResult a = resultA.get(20, TimeUnit.SECONDS);
            JoinResult b = resultB.get(20, TimeUnit.SECONDS);

            // 정확히 하나만 성공
            assertThat(List.of(a, b))
                    .containsExactlyInAnyOrder(
                            JoinResult.SUCCESS,
                            JoinResult.ALREADY_IN_ANOTHER_ROOM
                    );

            // then - 실제 PostgreSQL 데이터 검증
            boolean joinedA =
                    roomMemberRepository.existsByRoomIdAndMemberId(
                            roomId, memberAId
                    );

            boolean joinedB =
                    roomMemberRepository.existsByRoomIdAndMemberId(
                            roomBId, memberAId
                    );

            // 둘 중 정확히 하나만 true
            assertThat(joinedA ^ joinedB).isTrue();

            // 회원 A의 소속 정보는 하나
            assertThat(
                    roomMemberRepository.findByMemberId(memberAId)
            ).isPresent();

            // 기본 방장 2명 + 회원 A 1명
            long totalMemberships =
                    roomMemberRepository.countByRoomId(roomId)
                            + roomMemberRepository.countByRoomId(roomBId);

            assertThat(totalMemberships).isEqualTo(3L);

        } finally {
            start.countDown();
            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(10, TimeUnit.SECONDS)
            ).isTrue();
        }
    }

    @Test
    void concurrentLeaveAndJoin_maintainsSingleMembership()
            throws Exception {

        // given
        Long roomBId = createSecondRoom();

        // 회원 A가 먼저 A방에 가입
        studyRoomService.join(roomId, memberAId);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            // Thread 1: A방 탈퇴
            Future<Boolean> leaveResult = executor.submit(
                    () -> runAfterSignal(
                            ready,
                            start,
                            () -> {
                                studyRoomService.leave(
                                        roomId, memberAId
                                );
                                return true;
                            }
                    )
            );

            // Thread 2: B방 가입
            Future<JoinResult> joinResult = executor.submit(
                    () -> runAfterSignal(
                            ready,
                            start,
                            () -> tryJoin(roomBId, memberAId)
                    )
            );

            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            start.countDown();

            boolean left =
                    leaveResult.get(20, TimeUnit.SECONDS);

            JoinResult joined =
                    joinResult.get(20, TimeUnit.SECONDS);

            assertThat(left).isTrue();

            // A방에서는 반드시 탈퇴된 상태
            assertThat(
                    roomMemberRepository.existsByRoomIdAndMemberId(
                            roomId, memberAId
                    )
            ).isFalse();

            boolean inRoomB =
                    roomMemberRepository.existsByRoomIdAndMemberId(
                            roomBId, memberAId
                    );

            if (joined == JoinResult.SUCCESS) {
                // 탈퇴가 먼저 완료됐다면 B방 가입 성공
                assertThat(inRoomB).isTrue();

                assertThat(
                        roomMemberRepository.findByMemberId(memberAId)
                ).isPresent();

            } else {
                // 가입 요청이 먼저 처리됐다면 가입 거부
                assertThat(joined)
                        .isEqualTo(
                                JoinResult.ALREADY_IN_ANOTHER_ROOM
                        );

                assertThat(inRoomB).isFalse();

                // 이후 탈퇴가 처리되어 소속 없음
                assertThat(
                        roomMemberRepository.findByMemberId(memberAId)
                ).isEmpty();
            }

        } finally {
            start.countDown();
            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(10, TimeUnit.SECONDS)
            ).isTrue();
        }
    }

    @Test
    void concurrentStartAndLeave_neverCreatesOrphanActiveSession()
            throws Exception {

        // given - 회원 A가 A방에 가입한 상태
        studyRoomService.join(roomId, memberAId);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            // Thread 1: 공부 시작
            Future<StartResult> startResult = executor.submit(
                    () -> runAfterSignal(
                            ready,
                            start,
                            this::tryStartStudy
                    )
            );

            // Thread 2: 방 탈퇴
            Future<LeaveResult> leaveResult = executor.submit(
                    () -> runAfterSignal(
                            ready,
                            start,
                            this::tryLeaveRoom
                    )
            );

            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            start.countDown();

            StartResult studying =
                    startResult.get(20, TimeUnit.SECONDS);

            LeaveResult leaving =
                    leaveResult.get(20, TimeUnit.SECONDS);

            // 실제 DB에서 최종 상태 확인
            boolean isMember =
                    roomMemberRepository.existsByRoomIdAndMemberId(
                            roomId,
                            memberAId
                    );

            boolean hasActiveSession =
                    sessionRepository.findByMemberIdAndStatusIn(
                            memberAId,
                            List.of(
                                    StudySessionStatus.STUDYING,
                                    StudySessionStatus.PAUSED
                            )
                    ).isPresent();

            if (studying == StartResult.SUCCESS) {

                // 공부 시작이 먼저 완료된 경우
                assertThat(leaving)
                        .isEqualTo(
                                LeaveResult.ACTIVE_SESSION_EXISTS
                        );

                // 공부 중이므로 방 소속 유지
                assertThat(isMember).isTrue();
                assertThat(hasActiveSession).isTrue();

            } else {

                // 방 탈퇴가 먼저 완료된 경우
                assertThat(studying)
                        .isEqualTo(StartResult.NOT_JOINED);

                assertThat(leaving)
                        .isEqualTo(LeaveResult.SUCCESS);

                // 소속도 없고 공부 세션도 없어야 한다
                assertThat(isMember).isFalse();
                assertThat(hasActiveSession).isFalse();
            }

            // 핵심 불변식:
            // 활성 세션이 있으면 반드시 방 소속이어야 한다.
            assertThat(!hasActiveSession || isMember)
                    .isTrue();

        } finally {
            start.countDown();
            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(10, TimeUnit.SECONDS)
            ).isTrue();
        }
    }

    private boolean attemptJoin(UUID memberId,
                                CountDownLatch ready,
                                CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("동시 시작 신호를 받지 못했습니다.");
        }
        try {
            studyRoomService.join(roomId, memberId);
            return true;
        } catch (BusinessException e) {
            if (e.getErrorCode() == ErrorCode.ROOM_FULL) {
                return false;
            }
            throw e;
        }
    }

    private Long createSecondRoom() {
        return transactionTemplate.execute(status -> {

            Member owner = memberRepository.findById(memberBId)
                    .orElseThrow();

            StudyRoom roomB = roomRepository.saveAndFlush(
                    StudyRoom.builder()
                            .owner(owner)
                            .name("두 번째 스터디룸")
                            .description("단일 방 소속 동시성 테스트")
                            .capacity(2)
                            .build()
            );

            roomMemberRepository.saveAndFlush(
                    StudyRoomMember.builder()
                            .room(roomB)
                            .member(owner)
                            .build()
            );

            return roomB.getId();
        });
    }

    private <T> T runAfterSignal(
            CountDownLatch ready,
            CountDownLatch start,
            Callable<T> action
    ) throws Exception {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("동시 시작 신호 대기 시간 초과");
        }

        return action.call();
    }

    private enum JoinResult {
        SUCCESS,
        ALREADY_IN_ANOTHER_ROOM
    }

    private JoinResult tryJoin(
            Long targetRoomId,
            UUID targetMemberId
    ) {
        try {
            studyRoomService.join(targetRoomId, targetMemberId);
            return JoinResult.SUCCESS;

        } catch (BusinessException ex) {
            if (ex.getErrorCode()
                    == ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM) {
                return JoinResult.ALREADY_IN_ANOTHER_ROOM;
            }

            throw ex;
        }
    }


    private enum StartResult {
        SUCCESS,
        NOT_JOINED
    }

    private enum LeaveResult {
        SUCCESS,
        ACTIVE_SESSION_EXISTS
    }

    private StartResult tryStartStudy() {
        try {
            studySessionService.start(roomId, memberAId);
            return StartResult.SUCCESS;

        } catch (BusinessException ex) {
            if (ex.getErrorCode() == ErrorCode.ROOM_NOT_JOINED) {
                return StartResult.NOT_JOINED;
            }
            throw ex;
        }
    }

    private LeaveResult tryLeaveRoom() {
        try {
            studyRoomService.leave(roomId, memberAId);
            return LeaveResult.SUCCESS;

        } catch (BusinessException ex) {
            if (ex.getErrorCode() == ErrorCode.ACTIVE_SESSION_EXISTS) {
                return LeaveResult.ACTIVE_SESSION_EXISTS;
            }
            throw ex;
        }
    }
}
