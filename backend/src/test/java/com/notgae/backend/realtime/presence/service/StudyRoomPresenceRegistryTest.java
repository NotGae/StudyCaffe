package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.presence.dto.StudyRoomPresenceResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class StudyRoomPresenceRegistryTest {

    private static final Long ROOM_ID = 3L;

    private StudyRoomPresenceRegistry registry;

    private UUID memberA;
    private UUID memberB;

    @BeforeEach
    void setUp() {
        registry = new StudyRoomPresenceRegistry();
        memberA = UUID.randomUUID();
        memberB = UUID.randomUUID();
    }

    @Test
    void firstSubscription_marksMemberOnline() {

        // when
        StudyRoomPresenceResponse response =
                registry.subscribe(
                        "session-1",
                        "sub-1",
                        ROOM_ID,
                        memberA
                );

        // then
        assertThat(response).isNotNull();
        assertThat(response.onlineCount()).isEqualTo(1);

        assertThat(response.onlineMemberIds())
                .containsExactly(memberA);

        assertThat(response.version()).isPositive();
    }

    @Test
    void multipleTabs_countAsOneMember() {

        // given - 회원 A의 첫 번째 탭
        var first = registry.subscribe(
                "session-1", "sub-1",
                ROOM_ID, memberA
        );

        // when - 같은 회원의 두 번째 탭
        var second = registry.subscribe(
                "session-2", "sub-1",
                ROOM_ID, memberA
        );

        // then
        assertThat(first).isNotNull();

        // 두 번째 탭은 온라인 인원 변화를 발생시키지 않음
        assertThat(second).isNull();

        var snapshot = registry.snapshot(ROOM_ID);

        assertThat(snapshot.onlineCount()).isEqualTo(1);
        assertThat(snapshot.onlineMemberIds())
                .containsExactly(memberA);

        assertThat(snapshot.version())
                .isEqualTo(first.version());
    }

    @Test
    void closingOneTab_keepsMemberOnline() {

        // given
        registry.subscribe(
                "session-1", "sub-1",
                ROOM_ID, memberA
        );

        registry.subscribe(
                "session-2", "sub-1",
                ROOM_ID, memberA
        );

        // when - 첫 번째 탭 종료
        List<StudyRoomPresenceResponse> changed =
                registry.disconnect("session-1");

        // then - 여전히 온라인
        assertThat(changed).isEmpty();

        assertThat(
                registry.snapshot(ROOM_ID).onlineCount()
        ).isEqualTo(1);

        // when - 마지막 탭 종료
        changed = registry.disconnect("session-2");

        // then - 이제 오프라인
        assertThat(changed).hasSize(1);

        assertThat(changed.get(0).onlineCount())
                .isZero();

        assertThat(
                registry.snapshot(ROOM_ID).onlineMemberIds()
        ).isEmpty();
    }

    @Test
    void unsubscribe_removesOnlyThatSubscription() {

        // 같은 소켓에서 구독 2개 생성
        registry.subscribe(
                "session-1", "sub-1",
                ROOM_ID, memberA
        );

        registry.subscribe(
                "session-1", "sub-2",
                ROOM_ID, memberA
        );

        // 첫 번째 구독 해제
        var first =
                registry.unsubscribe("session-1", "sub-1");

        assertThat(first).isNull();

        assertThat(
                registry.snapshot(ROOM_ID).onlineCount()
        ).isEqualTo(1);

        // 마지막 구독 해제
        var second =
                registry.unsubscribe("session-1", "sub-2");

        assertThat(second).isNotNull();
        assertThat(second.onlineCount()).isZero();
    }

    @Test
    void duplicateSubscribeEvent_isIdempotent() {

        // given
        var first = registry.subscribe(
                "session-1", "sub-1",
                ROOM_ID, memberA
        );

        // when - 동일 세션 + 동일 구독 ID
        var duplicated = registry.subscribe(
                "session-1", "sub-1",
                ROOM_ID, memberA
        );

        // then
        assertThat(duplicated).isNull();

        assertThat(
                registry.snapshot(ROOM_ID).onlineCount()
        ).isEqualTo(1);

        assertThat(
                registry.snapshot(ROOM_ID).version()
        ).isEqualTo(first.version());
    }

    @Test
    void duplicateDisconnect_doesNotChangeState() {

        registry.subscribe(
                "session-1", "sub-1",
                ROOM_ID, memberA
        );

        var first = registry.disconnect("session-1");
        var second = registry.disconnect("session-1");

        assertThat(first).hasSize(1);
        assertThat(second).isEmpty();

        assertThat(
                registry.snapshot(ROOM_ID).onlineCount()
        ).isZero();
    }

    @Test
    void twoDifferentMembers_areCountedSeparately() {

        registry.subscribe(
                "session-A", "sub-1",
                ROOM_ID, memberA
        );

        var response = registry.subscribe(
                "session-B", "sub-1",
                ROOM_ID, memberB
        );

        assertThat(response.onlineCount()).isEqualTo(2);

        assertThat(response.onlineMemberIds())
                .containsExactlyInAnyOrder(memberA, memberB);

        // 회원 A만 종료
        var changed = registry.disconnect("session-A");

        assertThat(changed).hasSize(1);

        assertThat(changed.get(0).onlineCount())
                .isEqualTo(1);

        assertThat(changed.get(0).onlineMemberIds())
                .containsExactly(memberB);
    }
}