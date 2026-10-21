package com.notgae.backend.realtime.studystatus.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;
import com.notgae.backend.realtime.studystatus.dto.RoomStudyState;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomStudyStatusQueryServiceTest {

    private static final Long ROOM_ID = 3L;

    private static final Instant NOW =
            Instant.parse("2026-10-20T02:30:00Z");

    @Mock StudyRoomAuthorizationService authorizationService;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudySessionRepository sessionRepository;

    private RoomStudyStatusQueryService service;

    @BeforeEach
    void setUp() {
        service = new RoomStudyStatusQueryService(
                authorizationService,
                roomMemberRepository,
                sessionRepository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void snapshot_includesStudyingAndIdleMembers() {

        UUID memberAId = UUID.randomUUID();
        UUID memberBId = UUID.randomUUID();

        Member memberA = mock(Member.class);
        Member memberB = mock(Member.class);

        StudyRoomMember membershipA =
                mock(StudyRoomMember.class);

        StudyRoomMember membershipB =
                mock(StudyRoomMember.class);

        StudySession activeSession =
                mock(StudySession.class);

        when(memberA.getId()).thenReturn(memberAId);
        when(memberB.getId()).thenReturn(memberBId);

        when(membershipA.getMember())
                .thenReturn(memberA);

        when(membershipB.getMember())
                .thenReturn(memberB);

        when(roomMemberRepository.findAllByRoomIdOrderByIdAsc(
                ROOM_ID
        )).thenReturn(
                List.of(membershipA, membershipB)
        );

        when(activeSession.getMember())
                .thenReturn(memberA);

        when(activeSession.getId()).thenReturn(50L);

        when(activeSession.getStatus())
                .thenReturn(StudySessionStatus.STUDYING);

        when(activeSession.getAccumulatedSeconds())
                .thenReturn(600L);

        when(activeSession.getLastResumedAt())
                .thenReturn(NOW.minusSeconds(60));

        when(sessionRepository.findActiveByRoomId(
                ROOM_ID,
                List.of(
                        StudySessionStatus.STUDYING,
                        StudySessionStatus.PAUSED
                )
        )).thenReturn(List.of(activeSession));

        // when
        var result = service.getSnapshot(
                ROOM_ID,
                memberAId
        );

        // then
        assertThat(result.roomId()).isEqualTo(ROOM_ID);
        assertThat(result.serverTime()).isEqualTo(NOW);
        assertThat(result.members()).hasSize(2);

        var first = result.members().get(0);

        assertThat(first.memberId()).isEqualTo(memberAId);
        assertThat(first.sessionId()).isEqualTo(50L);
        assertThat(first.status())
                .isEqualTo(RoomStudyState.STUDYING);
        assertThat(first.accumulatedSeconds())
                .isEqualTo(600L);

        var second = result.members().get(1);

        assertThat(second.memberId()).isEqualTo(memberBId);
        assertThat(second.status())
                .isEqualTo(RoomStudyState.IDLE);
        assertThat(second.sessionId()).isNull();
        assertThat(second.accumulatedSeconds()).isZero();

        verify(authorizationService)
                .verifyMembership(memberAId, ROOM_ID);
    }

    @Test
    void outsider_cannotReadRoomStudyStatus() {

        UUID outsiderId = UUID.randomUUID();

        doThrow(new AccessDeniedException("not a member"))
                .when(authorizationService)
                .verifyMembership(outsiderId, ROOM_ID);

        assertThatThrownBy(() ->
                service.getSnapshot(
                        ROOM_ID,
                        outsiderId
                )
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(
                roomMemberRepository,
                sessionRepository
        );
    }
}