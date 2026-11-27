package com.notgae.backend.realtime.presence.service;

import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class StudyRoomOwnerConnectionRegistry {

    // 전체 STOMP sessionId의 소유권은 원자적으로 관리한다.
    private final ConcurrentMap<String, UUID> sessionOwners =
            new ConcurrentHashMap<>();

    // 회원별로 독립된 락과 연결 상태를 가진다.
    // 과거 generation 재사용(ABA)을 막기 위해 상태 객체를 제거하지 않는다.
    private final ConcurrentMap<UUID, MemberState> memberStates =
            new ConcurrentHashMap<>();

    private static final class MemberState {
        private final Set<String> sessions = new HashSet<>();
        private long generation;
        // 읽기(isCurrent/snapshot/connectionCount)를 lock-free로 제공하여
        // Coordinator 전역 락이 특정 회원의 MemberState 락(DB 트랜잭션 점유)을 기다리지 않게 한다.
        private volatile ConnectionSnapshot snapshot;

        private MemberState(UUID memberId) {
            this.snapshot = new ConnectionSnapshot(memberId, false, 0, 0L);
        }

        private void publishSnapshot(UUID memberId) {
            int count = sessions.size();
            this.snapshot = new ConnectionSnapshot(
                    memberId,
                    count > 0,
                    count,
                    generation
            );
        }
    }

    private MemberState stateFor(UUID memberId) {
        return memberStates.computeIfAbsent(
                memberId,
                MemberState::new
        );
    }

    /** 같은 회원의 첫 연결에만 ONLINE 전이를 반환한다. */
    public Optional<Transition> connected(
            String sessionId,
            UUID memberId
    ) {
        requireSessionId(sessionId);
        Objects.requireNonNull(memberId, "memberId");

        MemberState state = stateFor(memberId);
        synchronized (state) {
            UUID previousOwner = sessionOwners.putIfAbsent(
                    sessionId,
                    memberId
            );

            if (memberId.equals(previousOwner)) {
                return Optional.empty();
            }
            if (previousOwner != null) {
                throw new IllegalStateException(
                        "이미 다른 회원에게 등록된 WebSocket 세션입니다."
                );
            }

            boolean wasOffline = state.sessions.isEmpty();
            state.sessions.add(sessionId);

            if (!wasOffline) {
                state.publishSnapshot(memberId);
                return Optional.empty();
            }

            long generation = nextGeneration(state);
            state.publishSnapshot(memberId);
            return Optional.of(new Transition(
                    memberId,
                    true,
                    generation
            ));
        }
    }

    /** 마지막 연결이 종료됐을 때만 OFFLINE 전이를 반환한다. */
    public Optional<Transition> disconnected(String sessionId) {
        requireSessionId(sessionId);

        UUID memberId = sessionOwners.get(sessionId);
        if (memberId == null) {
            return Optional.empty();
        }

        MemberState state = memberStates.get(memberId);
        if (state == null) {
            return Optional.empty();
        }

        synchronized (state) {
            // 이 사이 sessionId가 해제·재사용됐더라도 새 소유권은 지우지 않는다.
            if (!sessionOwners.remove(sessionId, memberId)) {
                return Optional.empty();
            }

            if (!state.sessions.remove(sessionId)) {
                return Optional.empty();
            }
            if (!state.sessions.isEmpty()) {
                state.publishSnapshot(memberId);
                return Optional.empty();
            }

            long generation = nextGeneration(state);
            state.publishSnapshot(memberId);
            return Optional.of(new Transition(
                    memberId,
                    false,
                    generation
            ));
        }
    }

    public boolean isOnline(UUID memberId) {
        return connectionCount(memberId) > 0;
    }

    public int connectionCount(UUID memberId) {
        if (memberId == null) {
            return 0;
        }
        MemberState state = memberStates.get(memberId);
        if (state == null) {
            return 0;
        }
        return state.snapshot.connectionCount();
    }

    /** 이전 세대의 연결/종료 이벤트를 구별한다. */
    public boolean isCurrent(Transition transition) {
        Objects.requireNonNull(transition, "transition");

        MemberState state = transition.memberId() == null
                ? null : memberStates.get(transition.memberId());
        if (state == null) {
            return transition.generation() == 0L && !transition.online();
        }
        ConnectionSnapshot current = state.snapshot;
        return current.generation() == transition.generation()
                && current.online() == transition.online();
    }

    public ConnectionSnapshot snapshot(UUID memberId) {
        Objects.requireNonNull(memberId, "memberId");

        MemberState state = memberStates.get(memberId);
        if (state == null) {
            return new ConnectionSnapshot(memberId, false, 0, 0L);
        }
        return state.snapshot;
    }

    private long nextGeneration(MemberState state) {
        state.generation = Math.addExact(state.generation, 1L);
        return state.generation;
    }

    private void requireSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "WebSocket sessionId가 필요합니다."
            );
        }
    }

    public record Transition(
            UUID memberId,
            boolean online,
            long generation
    ) {}

    public record ConnectionSnapshot(
            UUID memberId,
            boolean online,
            int connectionCount,
            long generation
    ) {}

    /**
     * 현재 회원이 지정한 generation의 OFFLINE 상태일 때만 실행한다.
     * 해당 회원의 락을 action 종료까지 유지하여 재접속과 DB 커밋을 직렬화한다.
     * 다른 회원의 연결 처리에는 영향을 주지 않는다.
     */
    public boolean runIfStillOffline(
            UUID memberId,
            long expectedGeneration,
            Runnable action
    ) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(action, "action");

        if (expectedGeneration <= 0L) {
            return false;
        }

        MemberState state = memberStates.get(memberId);
        if (state == null) {
            return false;
        }
        synchronized (state) {
            if (state.generation != expectedGeneration
                    || !state.sessions.isEmpty()) {
                return false;
            }
            action.run();
            return true;
        }
    }

    /**
     * 현재 회원이 ONLINE인 동안에만 실행한다.
     * action은 별도 @Transactional 서비스 호출을 통해 DB 커밋까지 끝내야 한다.
     */
    public boolean runIfOnline(
            UUID memberId,
            Runnable action
    ) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(action, "action");

        MemberState state = memberStates.get(memberId);
        if (state == null) {
            return false;
        }
        synchronized (state) {
            if (state.sessions.isEmpty()) {
                return false;
            }
            action.run();
            return true;
        }
    }
}
