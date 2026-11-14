package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomBan;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.repository.StudyRoomBanRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomModerationServiceTest {

    private static final Long ROOM_ID = 3L;

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock MemberRepository memberRepository;
    @Mock StudySessionRepository sessionRepository;
    @Mock StudySessionSegmentRepository segmentRepository;
    @Mock StudyRoomBanRepository banRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock Clock clock;

    @InjectMocks
    StudyRoomModerationService service;

    private UUID ownerId;
    private UUID targetId;

    private Member owner;
    private Member target;
    private StudyRoom room;
    private StudyRoomMember membership;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        targetId = UUID.randomUUID();

        owner = mock(Member.class);
        target = mock(Member.class);
        // 방장 검증 등 StudyRoom 도메인 메서드를 실제로 실행한다.
        // Mockito mock(StudyRoom.class)의 boolean 기본 반환값 false 문제를 회피한다.
        lenient().when(owner.getId()).thenReturn(ownerId);

        room = StudyRoom.builder()
                .owner(owner)
                .name("테스트 스터디룸")
                .description("강퇴 및 밴 권한 테스트")
                .capacity(5)
                .visibility(StudyRoomVisibility.PUBLIC)
                .passwordHash(null)
                .build();
        ReflectionTestUtils.setField(room, "id", ROOM_ID);

        membership = mock(StudyRoomMember.class);
    }

    private void stubValidKick() {

        when(memberRepository.findByIdForUpdate(targetId))
                .thenReturn(Optional.of(target));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        when(roomMemberRepository.findByRoomIdAndMemberId(
                ROOM_ID, targetId
        )).thenReturn(Optional.of(membership));
    }

    @Test
    void kick_idleMember_success() {

        stubValidKick();

        service.kick(ROOM_ID, ownerId, targetId);

        verify(roomMemberRepository).delete(membership);

        verify(eventPublisher).publishEvent(
                new StudyRoomAccessRevokedEvent(targetId)
        );

        verify(sessionRepository)
                .findByMemberIdAndStatusIn(eq(targetId), any());
    }

    @Test
    void kick_studyingMember_finishesSession() {

        stubValidKick();

        Instant startedAt =
                Instant.parse("2026-10-28T01:00:00Z");

        Instant kickedAt = startedAt.plusSeconds(120);

        StudySession session = StudySession.builder()
                .member(target)
                .room(room)
                .now(startedAt)
                .build();


        when(sessionRepository.findByMemberIdAndStatusIn(
                eq(targetId), any()
        )).thenReturn(Optional.of(session));

        when(clock.instant()).thenReturn(kickedAt);

        service.kick(ROOM_ID, ownerId, targetId);

        assertThat(session.getStatus())
                .isEqualTo(StudySessionStatus.COMPLETED);

        assertThat(session.getAccumulatedSeconds())
                .isEqualTo(120L);

        assertThat(session.getEndedAt())
                .isEqualTo(kickedAt);

        verify(roomMemberRepository).delete(membership);
        verify(eventPublisher).publishEvent(
                new StudyRoomAccessRevokedEvent(targetId)
        );
    }

    @Test
    void kick_nonOwner_denied() {

        when(memberRepository.findByIdForUpdate(targetId))
                .thenReturn(Optional.of(target));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        UUID otherId = UUID.randomUUID();

        assertThatThrownBy(() ->
                service.kick(ROOM_ID, otherId, targetId)
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_OWNER_ONLY)
        );

        verify(roomMemberRepository, never())
                .delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void kick_ownerSelf_denied() {

        when(memberRepository.findByIdForUpdate(ownerId))
                .thenReturn(Optional.of(owner));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        assertThatThrownBy(() ->
                service.kick(ROOM_ID, ownerId, ownerId)
        ).isInstanceOf(ResponseStatusException.class);

        verify(roomMemberRepository, never())
                .delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("밴되지 않은 회원은 밴 기록을 생성한다")
    void ban_memberNotJoined_success() {

        // given
        when(memberRepository.findByIdForUpdate(targetId))
                .thenReturn(Optional.of(target));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        when(roomMemberRepository.findByRoomIdAndMemberId(
                ROOM_ID, targetId
        )).thenReturn(Optional.empty());

        // when
        service.ban(ROOM_ID, ownerId, targetId);

        // then
        ArgumentCaptor<StudyRoomBan> captor =
                ArgumentCaptor.forClass(StudyRoomBan.class);

        verify(banRepository).save(captor.capture());

        StudyRoomBan saved = captor.getValue();

        assertThat(saved.getRoom()).isSameAs(room);
        assertThat(saved.getMember()).isSameAs(target);
        assertThat(saved.getBannedBy()).isSameAs(owner);

        // 이미 방에 없는 회원은 소켓 종료 이벤트 불필요
        verifyNoInteractions(eventPublisher);
        verify(roomMemberRepository, never()).delete(any());
    }

    @Test
    @DisplayName("밴 해제는 밴 기록만 제거한다")
    void unban_success() {

        StudyRoomBan existingBan = mock(StudyRoomBan.class);

        when(memberRepository.findByIdForUpdate(targetId))
                .thenReturn(Optional.of(target));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        when(banRepository.findByRoom_IdAndMember_Id(
                ROOM_ID, targetId
        )).thenReturn(Optional.of(existingBan));

        service.unban(ROOM_ID, ownerId, targetId);

        verify(banRepository).delete(existingBan);

        // 밴 해제는 자동 가입시키지 않음
        verify(roomMemberRepository, never()).save(any());

        // 새로운 연결을 열거나 강제 종료하는 이벤트 없음
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("이미 밴된 회원을 다시 밴하면 409를 반환한다")
    void ban_alreadyBanned() {

        // given
        stubAuthorizedRoomForBan();

        when(banRepository.existsByRoom_IdAndMember_Id(
                ROOM_ID,
                targetId
        )).thenReturn(true);

        // when & then
        assertThatThrownBy(() ->
                service.ban(ROOM_ID, ownerId, targetId)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(409)
        );

        // 중복 밴 기록 생성 금지
        verify(banRepository, never())
                .save(any());

        // 기존 회원 상태 변경 금지
        verify(roomMemberRepository, never())
                .delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("방장은 자기 자신을 밴할 수 없다")
    void ban_ownerSelf() {

        // given
        when(memberRepository.findByIdForUpdate(ownerId))
                .thenReturn(Optional.of(owner));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        // when & then
        assertThatThrownBy(() ->
                service.ban(
                        ROOM_ID,
                        ownerId,
                        ownerId
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(400)
        );

        verify(banRepository, never())
                .save(any());

        verify(roomMemberRepository, never())
                .delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("방장이 아닌 회원은 다른 회원을 밴할 수 없다")
    void ban_nonOwner() {

        // given
        UUID nonOwnerId = UUID.randomUUID();

        when(memberRepository.findByIdForUpdate(targetId))
                .thenReturn(Optional.of(target));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


        // when & then
        assertThatThrownBy(() ->
                service.ban(
                        ROOM_ID,
                        nonOwnerId,
                        targetId
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_OWNER_ONLY)
        );

        verify(banRepository, never())
                .save(any());

        verify(roomMemberRepository, never())
                .delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("공부 중인 회원을 밴하면 누적 시간을 정산하고 세션을 종료한다")
    void ban_studyingMember() {

        // given
        stubAuthorizedRoomForBan();

        Instant startedAt =
                Instant.parse("2026-10-28T01:00:00Z");

        Instant bannedAt =
                startedAt.plusSeconds(1800);

        // 실제 StudySession 엔티티 생성
        StudySession session = StudySession.builder()
                .member(target)
                .room(room)
                .now(startedAt)
                .build();


        when(roomMemberRepository.findByRoomIdAndMemberId(
                ROOM_ID,
                targetId
        )).thenReturn(Optional.of(membership));

        when(sessionRepository.findByMemberIdAndStatusIn(
                eq(targetId),
                any()
        )).thenReturn(Optional.of(session));

        when(clock.instant())
                .thenReturn(bannedAt);

        // when
        service.ban(
                ROOM_ID,
                ownerId,
                targetId
        );

        // then
        assertThat(session.getStatus())
                .isEqualTo(StudySessionStatus.COMPLETED);

        // 30분 공부 시간이 보존되어야 함
        assertThat(session.getAccumulatedSeconds())
                .isEqualTo(1800L);

        assertThat(session.getEndedAt())
                .isEqualTo(bannedAt);

        assertThat(session.getLastResumedAt())
                .isNull();

        // 밴 기록 저장
        verify(banRepository)
                .save(any(StudyRoomBan.class));

        // 소속 관계 제거
        verify(roomMemberRepository)
                .delete(membership);

        // WebSocket 접근 권한 회수 이벤트
        verify(eventPublisher).publishEvent(
                new StudyRoomAccessRevokedEvent(targetId)
        );
    }

    @Test
    @DisplayName("일시정지 중 밴되면 일시정지 시간은 누적하지 않는다")
    void ban_pausedMember() {

        // given
        stubAuthorizedRoomForBan();

        Instant startedAt =
                Instant.parse("2026-10-28T01:00:00Z");

        Instant pausedAt =
                startedAt.plusSeconds(600);

        Instant bannedAt =
                startedAt.plusSeconds(3600);

        StudySession session = StudySession.builder()
                .member(target)
                .room(room)
                .now(startedAt)
                .build();

        // 10분 공부 후 일시정지
        session.pause(pausedAt);

        assertThat(session.getStatus())
                .isEqualTo(StudySessionStatus.PAUSED);

        assertThat(session.getAccumulatedSeconds())
                .isEqualTo(600L);


        when(roomMemberRepository.findByRoomIdAndMemberId(
                ROOM_ID,
                targetId
        )).thenReturn(Optional.of(membership));

        when(sessionRepository.findByMemberIdAndStatusIn(
                eq(targetId),
                any()
        )).thenReturn(Optional.of(session));

        when(clock.instant())
                .thenReturn(bannedAt);

        // when
        service.ban(
                ROOM_ID,
                ownerId,
                targetId
        );

        // then
        assertThat(session.getStatus())
                .isEqualTo(StudySessionStatus.COMPLETED);

        // 50분의 일시정지 시간은 포함되지 않음
        assertThat(session.getAccumulatedSeconds())
                .isEqualTo(600L);

        assertThat(session.getEndedAt())
                .isEqualTo(bannedAt);

        assertThat(session.getLastResumedAt())
                .isNull();

        verify(banRepository)
                .save(any(StudyRoomBan.class));

        verify(roomMemberRepository)
                .delete(membership);

        verify(eventPublisher).publishEvent(
                new StudyRoomAccessRevokedEvent(targetId)
        );
    }

    @Test
    @DisplayName("밴되지 않은 회원의 밴 해제 요청은 404를 반환한다")
    void unban_notBanned() {

        // given
        stubAuthorizedRoomForBan();

        when(banRepository.findByRoom_IdAndMember_Id(
                ROOM_ID,
                targetId
        )).thenReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() ->
                service.unban(
                        ROOM_ID,
                        ownerId,
                        targetId
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(404)
        );

        // 삭제되면 안 됨
        verify(banRepository, never())
                .delete(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("방장이 아닌 회원은 밴 목록을 조회할 수 없다")
    void getBans_nonOwner() {

        // given
        UUID nonOwnerId = UUID.randomUUID();

        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(room));


        // when & then
        assertThatThrownBy(() ->
                service.getBans(
                        ROOM_ID,
                        nonOwnerId
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_OWNER_ONLY)
        );

        // 권한이 없는 사용자는 목록을 조회하지 않음
        verify(banRepository, never())
                .findAllForRoom(anyLong());
    }

    private void stubAuthorizedRoomForBan() {

        when(memberRepository.findByIdForUpdate(targetId))
                .thenReturn(Optional.of(target));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));


    }
}
