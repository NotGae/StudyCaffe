package com.notgae.backend.realtime.presence.service;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
public class StudyRoomOwnerConnectionRegistry {

    // sessionId -> memberId
    private final Map<String, UUID> sessionOwners =
            new HashMap<>();

    // memberId -> 활성 sessionId 집합
    private final Map<UUID, Set<String>> memberSessions =
            new HashMap<>();

    // 회원별 연결 상태 변경 세대
    private final Map<UUID, Long> generations =
            new HashMap<>();

    /**
     * 인증된 STOMP 세션 연결.
     *
     * 같은 회원의 첫 연결에만 ONLINE 전이를 반환한다.
     */
    public synchronized Optional<Transition> connected(
            String sessionId,
            UUID memberId
    ) {
        requireSessionId(sessionId);
        Objects.requireNonNull(memberId, "memberId");

        UUID previousOwner = sessionOwners.get(sessionId);

        // CONNECT 이벤트 중복 수신
        if (memberId.equals(previousOwner)) {
            return Optional.empty();
        }

        // 다른 회원의 세션 ID로 재등록하는 것은 허용하지 않음
        if (previousOwner != null) {
            throw new IllegalStateException(
                    "이미 다른 회원에게 등록된 WebSocket 세션입니다."
            );
        }

        Set<String> sessions =
                memberSessions.computeIfAbsent(
                        memberId,
                        ignored -> new HashSet<>()
                );

        boolean wasOffline = sessions.isEmpty();

        sessions.add(sessionId);
        sessionOwners.put(sessionId, memberId);

        // 이미 다른 탭이 연결되어 있으면
        // 온라인 상태는 변경되지 않음
        if (!wasOffline) {
            return Optional.empty();
        }

        return Optional.of(
                new Transition(
                        memberId,
                        true,
                        nextGeneration(memberId)
                )
        );
    }

    /**
     * STOMP 세션 종료.
     *
     * 마지막 연결이 종료됐을 때만 OFFLINE 전이를 반환한다.
     * 동일한 DISCONNECT가 반복되어도 안전하다.
     */
    public synchronized Optional<Transition> disconnected(
            String sessionId
    ) {
        requireSessionId(sessionId);

        UUID memberId = sessionOwners.remove(sessionId);

        // 중복 DISCONNECT 또는 등록되지 않은 세션
        if (memberId == null) {
            return Optional.empty();
        }

        Set<String> sessions = memberSessions.get(memberId);

        if (sessions == null) {
            return Optional.empty();
        }

        sessions.remove(sessionId);

        // 다른 탭이 남아 있으면 ONLINE 유지
        if (!sessions.isEmpty()) {
            return Optional.empty();
        }

        memberSessions.remove(memberId);

        return Optional.of(
                new Transition(
                        memberId,
                        false,
                        nextGeneration(memberId)
                )
        );
    }

    public synchronized boolean isOnline(UUID memberId) {
        return connectionCount(memberId) > 0;
    }

    public synchronized int connectionCount(UUID memberId) {
        Set<String> sessions = memberSessions.get(memberId);

        return sessions == null ? 0 : sessions.size();
    }

    /**
     * 현재 연결 상태와 세대 번호를 함께 확인한다.
     *
     * 오래된 연결/종료 이벤트가 뒤늦게 처리되는 것을
     * 판단할 때 사용한다.
     */
    public synchronized boolean isCurrent(
            Transition transition
    ) {
        Objects.requireNonNull(transition);

        long currentGeneration = generations.getOrDefault(
                transition.memberId(),
                0L
        );

        return currentGeneration == transition.generation()
                && isOnline(transition.memberId())
                == transition.online();
    }

    public synchronized ConnectionSnapshot snapshot(
            UUID memberId
    ) {
        Objects.requireNonNull(memberId);

        int count = connectionCount(memberId);

        return new ConnectionSnapshot(
                memberId,
                count > 0,
                count,
                generations.getOrDefault(memberId, 0L)
        );
    }

    private long nextGeneration(UUID memberId) {

        long current = generations.getOrDefault(
                memberId,
                0L
        );

        long next = Math.addExact(current, 1L);
        generations.put(memberId, next);

        return next;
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
     * 현재 회원이 지정한 generation의 OFFLINE 상태일 때만
     * 중단 작업을 실행한다.
     *
     * 다른 스레드의 connected()/disconnected()와
     * 동일한 monitor를 사용하여 재접속과 중단 처리를 직렬화한다.
     *
     * 주의: action이 완료될 때까지 Registry의 락을 유지한다.
     */
    public synchronized boolean runIfStillOffline(
            UUID memberId,
            long expectedGeneration,
            Runnable action
    ) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(action, "action");

        if (expectedGeneration <= 0) {
            return false;
        }

        long currentGeneration =
                generations.getOrDefault(memberId, 0L);

        if (currentGeneration != expectedGeneration) {
            return false;
        }

        if (isOnline(memberId)) {
            return false;
        }

        action.run();

        return true;
    }

    /**
     * 회원이 온라인인 동안에만 작업을 실행한다.
     *
     * 작업이 끝날 때까지 연결 상태 변경과 직렬화한다.
     * action 내부에서는 별도 @Transactional 서비스가
     * 호출되어 DB COMMIT까지 완료되어야 한다.
     */
    public synchronized boolean runIfOnline(
            UUID memberId,
            Runnable action
    ) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(action, "action");

        if (!isOnline(memberId)) {
            return false;
        }

        action.run();
        return true;
    }
}