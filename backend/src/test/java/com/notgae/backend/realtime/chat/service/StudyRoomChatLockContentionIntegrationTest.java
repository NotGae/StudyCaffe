package com.notgae.backend.realtime.chat.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import com.notgae.backend.studyroom.service.StudyRoomModerationService;
import com.notgae.backend.studyroom.service.StudyRoomService;
import com.notgae.backend.studyroom.watch.service.StudyRoomVideoMetadataAttemptLimiter;
import com.notgae.backend.studyroom.watch.youtube.YoutubeVideoMetadataClient;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test",
                "spring.security.oauth2.client.registration.google.client-secret=test",
                "spring.security.oauth2.client.registration.naver.client-id=test",
                "spring.security.oauth2.client.registration.naver.client-secret=test"
        }
)
@Import(StudyRoomChatLockContentionIntegrationTest.TestConfig.class)
class StudyRoomChatLockContentionIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("chat_lock_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {
        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomModerationService moderationService;
    @Autowired StudyRoomChatService chatService;
    @Autowired StudyRoomChatMessageRepository chatRepository;
    @Autowired PlatformTransactionManager txManager;

    @MockitoBean SimpMessagingTemplate messagingTemplate;
    @MockitoBean RoomJoinAttemptLimiter joinAttemptLimiter;
    @MockitoBean YoutubeVideoMetadataClient youtubeClient;
    @MockitoBean StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    private UUID ownerId;
    private UUID memberAId;
    private UUID memberBId;
    private Long roomId;

    private TransactionTemplate requiresNewTx() {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    private Member createMember(String prefix) {
        String suffix = UUID.randomUUID().toString();
        return memberRepository.saveAndFlush(Member.createOAuthMember(
                prefix + "-" + suffix + "@test.local", prefix, null,
                OAuthProvider.GOOGLE, prefix + "-" + suffix
        ));
    }

    @BeforeEach
    void setUp() {
        ownerId = createMember("chat-owner").getId();
        memberAId = createMember("chat-a").getId();
        memberBId = createMember("chat-b").getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest("POST-11 채팅 락 테스트", "PostgreSQL 락 검증", 15)
        ).id();
        roomService.join(roomId, memberAId);
        roomService.join(roomId, memberBId);
        clearInvocations(messagingTemplate);
    }

    @Test
    @DisplayName("POST-11: 동일 방에서 서로 다른 회원의 동시 채팅이 StudyRoom 쓰기 락으로 서로 블로킹되지 않는다")
    void concurrentChatsInSameRoom_differentMembersDoNotBlockEachOther() throws Exception {
        CountDownLatch memberATxOpen = new CountDownLatch(1);
        CountDownLatch releaseMemberA = new CountDownLatch(1);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> txA = pool.submit(() -> requiresNewTx().executeWithoutResult(status -> {
                chatService.send(roomId, memberAId, "member A message");
                memberATxOpen.countDown();
                try {
                    assertThat(releaseMemberA.await(10, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));

            assertThat(memberATxOpen.await(5, TimeUnit.SECONDS)).isTrue();

            // Member A가 StudyRoom 락을 쥔 채 트랜잭션이 열려 있는 동안 Member B의 채팅은 블로킹 없이 완료되어야 한다.
            Future<?> txB = pool.submit(() ->
                    chatService.send(roomId, memberBId, "member B message")
            );

            txB.get(3, TimeUnit.SECONDS);
            assertThat(txA.isDone()).isFalse();

            releaseMemberA.countDown();
            txA.get(3, TimeUnit.SECONDS);

            assertThat(chatRepository.findAll().stream()
                    .filter(m -> m.getRoom().getId().equals(roomId))
                    .count()).isEqualTo(2L);
        } finally {
            releaseMemberA.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-11: 방 폐쇄(FOR UPDATE)와 채팅(FOR SHARE)은 엄격히 직렬화되어 폐쇄 후 채팅이 저장되지 않는다")
    void chatVsRoomClose_strictlySerialized_noChatAfterClose() throws Exception {
        roomService.leave(roomId, memberAId);
        roomService.leave(roomId, memberBId);

        CountDownLatch closeLocked = new CountDownLatch(1);
        CountDownLatch releaseClose = new CountDownLatch(1);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> closeTx = pool.submit(() -> requiresNewTx().executeWithoutResult(status -> {
                roomService.close(roomId, ownerId);
                closeLocked.countDown();
                try {
                    assertThat(releaseClose.await(10, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));

            assertThat(closeLocked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<?> chatTx = pool.submit(() ->
                    chatService.send(roomId, ownerId, "chat after close")
            );

            // close 트랜잭션이 커밋되기 전에는 채팅이 완료되지 않고 대기해야 함
            Thread.sleep(200);
            assertThat(chatTx.isDone()).isFalse();

            releaseClose.countDown();
            closeTx.get(3, TimeUnit.SECONDS);

            assertThatThrownBy(() -> chatTx.get(3, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(BusinessException.class)
                    .cause()
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROOM_NOT_ACTIVE);

            assertThat(chatRepository.findAll().stream()
                    .filter(m -> m.getRoom().getId().equals(roomId))
                    .count()).isZero();
        } finally {
            releaseClose.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-11: 강퇴·밴과 동일 회원 채팅은 Member 락으로 직렬화되어 강퇴/밴 후 채팅이 저장되지 않는다")
    void chatVsKickAndBan_strictlySerialized_noChatAfterEviction() throws Exception {
        CountDownLatch kickLocked = new CountDownLatch(1);
        CountDownLatch releaseKick = new CountDownLatch(1);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> kickTx = pool.submit(() -> requiresNewTx().executeWithoutResult(status -> {
                moderationService.kick(roomId, ownerId, memberAId);
                kickLocked.countDown();
                try {
                    assertThat(releaseKick.await(10, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));

            assertThat(kickLocked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<?> chatA = pool.submit(() ->
                    chatService.send(roomId, memberAId, "chat after kick")
            );

            Thread.sleep(200);
            assertThat(chatA.isDone()).isFalse();

            releaseKick.countDown();
            kickTx.get(3, TimeUnit.SECONDS);

            assertThatThrownBy(() -> chatA.get(3, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(BusinessException.class)
                    .cause()
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROOM_NOT_JOINED);

            // 밴 이후 채팅도 즉시 차단
            moderationService.ban(roomId, ownerId, memberBId);
            assertThatThrownBy(() -> chatService.send(roomId, memberBId, "chat after ban"))
                    .isInstanceOfSatisfying(BusinessException.class,
                            ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROOM_NOT_JOINED));
        } finally {
            releaseKick.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-11: 채팅 트랜잭션 롤백 시 메시지가 저장되거나 브로드캐스트되지 않는다")
    void chatRollback_doesNotPersistOrBroadcast() {
        requiresNewTx().executeWithoutResult(status -> {
            chatService.send(roomId, memberAId, "will rollback");
            status.setRollbackOnly();
        });

        assertThat(chatRepository.findAll().stream()
                .filter(m -> m.getRoom().getId().equals(roomId))
                .count()).isZero();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    @DisplayName("POST-11: 동일 방 10명 동시 채팅(20건)이 데드락·타임아웃 없이 모두 저장된다")
    void concurrentTenMembersChat_allSavedWithoutDeadlock() throws Exception {
        List<UUID> members = new ArrayList<>();
        members.add(memberAId);
        members.add(memberBId);
        for (int i = 0; i < 8; i++) {
            UUID id = createMember("chat-c" + i).getId();
            roomService.join(roomId, id);
            members.add(id);
        }

        CountDownLatch ready = new CountDownLatch(members.size());
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(members.size());
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < members.size(); i++) {
                UUID mId = members.get(i);
                int idx = i;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    chatService.send(roomId, mId, "burst-1-" + idx);
                    chatService.send(roomId, mId, "burst-2-" + idx);
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            long t0 = System.nanoTime();
            start.countDown();
            for (Future<?> f : futures) {
                f.get(15, TimeUnit.SECONDS);
            }
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0);
            System.out.println("POST-11_CONCURRENT_CHAT_ELAPSED_MS=" + elapsedMs);

            assertThat(chatRepository.findAll().stream()
                    .filter(m -> m.getRoom().getId().equals(roomId))
                    .count()).isEqualTo(20L);
        } finally {
            pool.shutdownNow();
        }
    }
}
