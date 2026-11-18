package com.notgae.backend.realtime.presence.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class StudyRoomOwnerConnectionRegistryTest {

    private static final UUID OWNER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private static final UUID GUEST_ID =
            UUID.fromString(
                    "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
            );

    private StudyRoomOwnerConnectionRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new StudyRoomOwnerConnectionRegistry();
    }

    @Test
    void firstConnection_changesOwnerToOnline() {

        var transition = registry.connected(
                "owner-session-1",
                OWNER_ID
        ).orElseThrow();

        assertThat(transition.online()).isTrue();
        assertThat(transition.generation()).isEqualTo(1L);

        assertThat(registry.isOnline(OWNER_ID)).isTrue();
        assertThat(registry.connectionCount(OWNER_ID))
                .isEqualTo(1);
    }

    @Test
    void secondTab_doesNotProduceAnotherOnlineTransition() {

        registry.connected("tab-1", OWNER_ID);

        var transition = registry.connected(
                "tab-2",
                OWNER_ID
        );

        assertThat(transition).isEmpty();
        assertThat(registry.connectionCount(OWNER_ID))
                .isEqualTo(2);

        assertThat(registry.snapshot(OWNER_ID).generation())
                .isEqualTo(1L);
    }

    @Test
    void disconnectingOneOfTwoTabs_keepsOwnerOnline() {

        registry.connected("tab-1", OWNER_ID);
        registry.connected("tab-2", OWNER_ID);

        var transition = registry.disconnected("tab-1");

        assertThat(transition).isEmpty();
        assertThat(registry.isOnline(OWNER_ID)).isTrue();
        assertThat(registry.connectionCount(OWNER_ID))
                .isEqualTo(1);
    }

    @Test
    void lastTabDisconnected_producesOfflineTransition() {

        registry.connected("tab-1", OWNER_ID);
        registry.connected("tab-2", OWNER_ID);

        registry.disconnected("tab-1");

        var transition = registry.disconnected(
                "tab-2"
        ).orElseThrow();

        assertThat(transition.online()).isFalse();
        assertThat(transition.generation()).isEqualTo(2L);

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(registry.connectionCount(OWNER_ID))
                .isZero();
    }

    @Test
    void duplicateDisconnect_isIgnored() {

        registry.connected("tab-1", OWNER_ID);

        assertThat(registry.disconnected("tab-1"))
                .isPresent();

        assertThat(registry.disconnected("tab-1"))
                .isEmpty();

        assertThat(registry.connectionCount(OWNER_ID))
                .isZero();
    }

    @Test
    void reconnect_invalidatesOldOfflineGeneration() {

        registry.connected("tab-1", OWNER_ID);

        var offline = registry.disconnected(
                "tab-1"
        ).orElseThrow();

        assertThat(registry.isCurrent(offline))
                .isTrue();

        var online = registry.connected(
                "tab-2",
                OWNER_ID
        ).orElseThrow();

        assertThat(online.generation()).isEqualTo(3L);
        assertThat(registry.isCurrent(online)).isTrue();

        // 30초 유예를 기다리던 이전 OFFLINE은
        // 더 이상 현재 상태가 아님
        assertThat(registry.isCurrent(offline))
                .isFalse();
    }

    @Test
    void guestConnections_doNotChangeOwnerCount() {

        registry.connected("owner-tab", OWNER_ID);
        registry.connected("guest-tab", GUEST_ID);

        registry.disconnected("guest-tab");

        assertThat(registry.connectionCount(OWNER_ID))
                .isEqualTo(1);

        assertThat(registry.isOnline(OWNER_ID))
                .isTrue();
    }

    @Test
    void duplicateConnectedEvent_isIgnored() {

        registry.connected("tab-1", OWNER_ID);

        assertThat(
                registry.connected("tab-1", OWNER_ID)
        ).isEmpty();

        assertThat(registry.connectionCount(OWNER_ID))
                .isEqualTo(1);
    }

    @Test
    void runIfStillOffline_rejectsStaleGeneration() {

        registry.connected("tab-1", OWNER_ID);

        var offline = registry.disconnected("tab-1")
                .orElseThrow();

        AtomicInteger executions = new AtomicInteger();

        boolean first = registry.runIfStillOffline(
                OWNER_ID,
                offline.generation(),
                executions::incrementAndGet
        );

        assertThat(first).isTrue();
        assertThat(executions.get()).isEqualTo(1);

        // 방장 재접속
        registry.connected("tab-2", OWNER_ID);

        boolean second = registry.runIfStillOffline(
                OWNER_ID,
                offline.generation(),
                executions::incrementAndGet
        );

        assertThat(second).isFalse();
        assertThat(executions.get()).isEqualTo(1);
    }

    @Test
    void reconnect_waitsUntilOfflineActionCompletes() throws Exception {

        registry.connected("tab-1", OWNER_ID);

        var offline = registry.disconnected("tab-1")
                .orElseThrow();

        CountDownLatch actionEntered = new CountDownLatch(1);
        CountDownLatch releaseAction = new CountDownLatch(1);
        CountDownLatch reconnectStarted = new CountDownLatch(1);

        var executor = Executors.newFixedThreadPool(2);

        try {
            // 스레드 1: 방장 오프라인 처리
            var offlineFuture = executor.submit(() ->
                    registry.runIfStillOffline(
                            OWNER_ID,
                            offline.generation(),
                            () -> {
                                actionEntered.countDown();

                                try {
                                    if (!releaseAction.await(
                                            10, TimeUnit.SECONDS
                                    )) {
                                        throw new IllegalStateException(
                                                "오프라인 처리 대기 시간 초과"
                                        );
                                    }
                                } catch (InterruptedException ex) {
                                    Thread.currentThread().interrupt();
                                    throw new IllegalStateException(ex);
                                }
                            }
                    )
            );

            assertThat(actionEntered.await(
                    5, TimeUnit.SECONDS
            )).isTrue();

            // 스레드 2: 오프라인 처리 중 방장 재접속
            var reconnectFuture = executor.submit(() -> {
                reconnectStarted.countDown();

                return registry.connected(
                        "tab-2",
                        OWNER_ID
                );
            });

            assertThat(reconnectStarted.await(
                    5, TimeUnit.SECONDS
            )).isTrue();

            // 오프라인 작업이 락을 보유 중이므로
            // 재접속 처리가 아직 완료되면 안 된다.
            assertThatThrownBy(() ->
                    reconnectFuture.get(
                            250, TimeUnit.MILLISECONDS
                    )
            ).isInstanceOf(TimeoutException.class);

            // 오프라인 작업 종료
            releaseAction.countDown();

            assertThat(offlineFuture.get(
                    5, TimeUnit.SECONDS
            )).isTrue();

            // 이후 재접속 정상 완료
            var online = reconnectFuture.get(
                    5, TimeUnit.SECONDS
            ).orElseThrow();

            assertThat(online.online()).isTrue();
            assertThat(online.generation()).isEqualTo(3L);

            assertThat(registry.isOnline(OWNER_ID)).isTrue();
            assertThat(registry.connectionCount(OWNER_ID))
                    .isEqualTo(1);

        } finally {
            releaseAction.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(
                    5, TimeUnit.SECONDS
            )).isTrue();
        }
    }
}