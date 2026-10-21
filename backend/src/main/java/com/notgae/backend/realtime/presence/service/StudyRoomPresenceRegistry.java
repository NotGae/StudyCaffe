package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.presence.dto.StudyRoomPresenceResponse;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StudyRoomPresenceRegistry {

    private record Subscription(
            Long roomId,
            UUID memberId
    ) {}

    // sessionId -> subscriptionId -> 회원/방
    private final Map<String, Map<String, Subscription>>
            subscriptions = new HashMap<>();

    // roomId -> memberId -> 활성 구독 개수
    private final Map<Long, Map<UUID, Integer>>
            onlineMembers = new HashMap<>();

    // 단일 서버 안에서 증가하는 상태 변경 버전
    private long version = 0L;

    // ========================================
    // 1. Presence 구독
    // ========================================

    public synchronized StudyRoomPresenceResponse subscribe(
            String sessionId,
            String subscriptionId,
            Long roomId,
            UUID memberId
    ) {
        Map<String, Subscription> sessionSubscriptions =
                subscriptions.computeIfAbsent(
                        sessionId,
                        key -> new HashMap<>()
                );

        // 중복 SUBSCRIBE 이벤트는 집계하지 않음
        if (sessionSubscriptions.containsKey(subscriptionId)) {
            return null;
        }

        sessionSubscriptions.put(
                subscriptionId,
                new Subscription(roomId, memberId)
        );

        Map<UUID, Integer> counts =
                onlineMembers.computeIfAbsent(
                        roomId,
                        key -> new HashMap<>()
                );

        int previous = counts.getOrDefault(memberId, 0);

        counts.put(memberId, previous + 1);

        // 이미 다른 탭으로 온라인인 회원이면
        // 접속자 목록에 변화가 없음
        if (previous > 0) {
            return null;
        }

        version++;

        return createSnapshot(roomId);
    }

    // ========================================
    // 2. Presence 구독 해제
    // ========================================

    public synchronized StudyRoomPresenceResponse unsubscribe(
            String sessionId,
            String subscriptionId
    ) {
        Map<String, Subscription> sessionSubscriptions =
                subscriptions.get(sessionId);

        if (sessionSubscriptions == null) {
            return null;
        }

        Subscription subscription =
                sessionSubscriptions.remove(subscriptionId);

        if (sessionSubscriptions.isEmpty()) {
            subscriptions.remove(sessionId);
        }

        if (subscription == null) {
            return null;
        }

        return decrement(subscription);
    }

    // ========================================
    // 3. WebSocket 연결 종료
    // ========================================

    public synchronized List<StudyRoomPresenceResponse> disconnect(
            String sessionId
    ) {
        Map<String, Subscription> sessionSubscriptions =
                subscriptions.remove(sessionId);

        if (sessionSubscriptions == null) {
            return List.of();
        }

        List<StudyRoomPresenceResponse> changed =
                new ArrayList<>();

        for (Subscription subscription
                : sessionSubscriptions.values()) {

            StudyRoomPresenceResponse result =
                    decrement(subscription);

            if (result != null) {
                changed.add(result);
            }
        }

        return List.copyOf(changed);
    }

    // ========================================
    // 4. 현재 접속자 조회
    // ========================================

    public synchronized StudyRoomPresenceResponse snapshot(
            Long roomId
    ) {
        return createSnapshot(roomId);
    }

    // ========================================
    // 내부 메서드
    // ========================================

    private StudyRoomPresenceResponse decrement(
            Subscription subscription
    ) {
        Long roomId = subscription.roomId();
        UUID memberId = subscription.memberId();

        Map<UUID, Integer> counts =
                onlineMembers.get(roomId);

        if (counts == null) {
            return null;
        }

        Integer current = counts.get(memberId);

        if (current == null) {
            return null;
        }

        // 다른 탭이나 구독이 아직 남아 있음
        if (current > 1) {
            counts.put(memberId, current - 1);
            return null;
        }

        // 마지막 구독 종료: 실제 오프라인 전환
        counts.remove(memberId);

        if (counts.isEmpty()) {
            onlineMembers.remove(roomId);
        }

        version++;

        return createSnapshot(roomId);
    }

    private StudyRoomPresenceResponse createSnapshot(
            Long roomId
    ) {
        Map<UUID, Integer> counts =
                onlineMembers.get(roomId);

        List<UUID> memberIds =
                counts == null
                        ? List.of()
                        : counts.keySet()
                        .stream()
                        .sorted()
                        .toList();

        return new StudyRoomPresenceResponse(
                roomId,
                version,
                memberIds,
                memberIds.size()
        );
    }

    public synchronized int activeSubscriptionCount(
            Long roomId,
            UUID memberId
    ) {
        Map<UUID, Integer> counts =
                onlineMembers.get(roomId);

        return counts == null
                ? 0
                : counts.getOrDefault(memberId, 0);
    }
}