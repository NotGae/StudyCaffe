package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomUpdateRequest;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomServiceTest {

    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock MemberRepository memberRepository;
    @Mock StudySessionRepository sessionRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks StudyRoomService service;

    private UUID ownerId;
    private UUID otherId;
    private Member owner;
    private StudyRoom room;
    private static final Long ROOM_ID = 1L;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        owner = mock(Member.class);
        room = mock(StudyRoom.class);
    }

    @Test
    @DisplayName("방에 소속되지 않은 회원은 방을 생성하고 자동 가입된다")
    void create_autoJoinsOwner() {
        // given
        lockedMember(ownerId, owner);

        when(roomMemberRepository.findByMemberId(ownerId))
                .thenReturn(Optional.empty());

        var request = new StudyRoomCreateRequest(
                "알고리즘 스터디",
                "문제 풀이",
                5
        );

        // when
        service.create(ownerId, request);

        // then
        verify(roomRepository).save(any(StudyRoom.class));
        verify(roomMemberRepository).save(any(StudyRoomMember.class));
    }

    @Test
    @DisplayName("이미 방에 소속된 회원은 새 방을 생성할 수 없다")
    void create_alreadyInAnotherRoom() {
        // given
        lockedMember(ownerId, owner);

        StudyRoomMember membership =
                mock(StudyRoomMember.class);

        when(roomMemberRepository.findByMemberId(ownerId))
                .thenReturn(Optional.of(membership));

        var request = new StudyRoomCreateRequest(
                "새로운 스터디룸",
                "테스트",
                5
        );

        // when & then
        assertError(
                ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM,
                () -> service.create(ownerId, request)
        );

        verify(roomRepository, never()).save(any());
        verify(roomMemberRepository, never()).save(any());
    }


    @Test
    @DisplayName("같은 방에 중복 가입할 수 없다")
    void join_alreadyJoined() {
        // given
        Member otherMember = mock(Member.class);
        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getId()).thenReturn(ROOM_ID);

        StudyRoomMember membership =
                mock(StudyRoomMember.class);

        when(membership.getRoom()).thenReturn(room);

        when(roomMemberRepository.findByMemberId(otherId))
                .thenReturn(Optional.of(membership));

        // when & then
        assertError(
                ErrorCode.ROOM_ALREADY_JOINED,
                () -> service.join(ROOM_ID, otherId)
        );

        verify(roomMemberRepository, never()).save(any());
    }

    @Test
    @DisplayName("정원에 도달한 방에는 가입할 수 없다")
    void join_roomFull() {
        Member otherMember = mock(Member.class);
        lockedMember(otherId, otherMember);

        activeLockedRoom();
        when(roomMemberRepository.countByRoomId(ROOM_ID)).thenReturn(5L);
        when(room.getCapacity()).thenReturn(5);

        assertError(ErrorCode.ROOM_FULL, () -> service.join(ROOM_ID, otherId));
        verify(roomMemberRepository, never()).save(any());
    }


    @Test
    @DisplayName("다른 방에 가입한 회원은 새로운 방에 가입할 수 없다")
    void join_alreadyInAnotherRoom() {
        // given
        Member otherMember = mock(Member.class);
        lockedMember(otherId, otherMember);
        activeLockedRoom();

        StudyRoom anotherRoom = mock(StudyRoom.class);
        when(anotherRoom.getId()).thenReturn(99L);

        StudyRoomMember membership =
                mock(StudyRoomMember.class);

        when(membership.getRoom()).thenReturn(anotherRoom);

        when(roomMemberRepository.findByMemberId(otherId))
                .thenReturn(Optional.of(membership));

        // when & then
        assertError(
                ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM,
                () -> service.join(ROOM_ID, otherId)
        );

        verify(roomMemberRepository, never()).save(any());
    }

    @Test
    @DisplayName("방장은 스터디룸을 탈퇴할 수 없다")
    void leave_ownerCannotLeave() {
        lockedMember(ownerId, owner);

        lockedRoom();
        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);

        assertError(ErrorCode.ROOM_OWNER_CANNOT_LEAVE, () -> service.leave(ROOM_ID, ownerId));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("활성 공부 세션이 있으면 탈퇴할 수 없다")
    void leave_activeSessionExists() {
        Member otherMember = mock(Member.class);
        lockedMember(otherId, otherMember);

        lockedRoom();
        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);
        StudyRoomMember membership = mock(StudyRoomMember.class);
        when(roomMemberRepository.findByRoomIdAndMemberId(ROOM_ID, otherId))
                .thenReturn(Optional.of(membership));
        when(sessionRepository.existsByMemberIdAndStatusIn(eq(otherId), any()))
                .thenReturn(true);

        assertError(ErrorCode.ACTIVE_SESSION_EXISTS, () -> service.leave(ROOM_ID, otherId));
        verify(roomMemberRepository, never()).delete(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("공부 세션이 없는 회원은 방을 탈퇴하고 접근 권한 회수 이벤트를 발행한다")
    void leave_success_publishesAccessRevokedEvent() {
        Member otherMember = mock(Member.class);
        lockedMember(otherId, otherMember);
        lockedRoom();

        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);

        StudyRoomMember membership = mock(StudyRoomMember.class);
        when(roomMemberRepository.findByRoomIdAndMemberId(ROOM_ID, otherId))
                .thenReturn(Optional.of(membership));
        // 활성 세션 없음: sessionRepository mock의 boolean 기본값 false

        service.leave(ROOM_ID, otherId);

        verify(roomMemberRepository).delete(membership);
        verify(eventPublisher).publishEvent(
                new StudyRoomAccessRevokedEvent(otherId)
        );
    }

    @Test
    @DisplayName("가입하지 않은 방에서는 탈퇴하거나 접근 권한 회수 이벤트를 발행할 수 없다")
    void leave_notJoined_doesNotPublishEvent() {
        Member otherMember = mock(Member.class);
        lockedMember(otherId, otherMember);
        lockedRoom();

        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);
        when(roomMemberRepository.findByRoomIdAndMemberId(ROOM_ID, otherId))
                .thenReturn(Optional.empty());

        assertError(ErrorCode.ROOM_NOT_JOINED, () -> service.leave(ROOM_ID, otherId));

        verify(roomMemberRepository, never()).delete(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("방장이 아닌 사용자는 스터디룸을 수정할 수 없다")
    void update_nonOwnerForbidden() {
        lockedRoom();
        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);
        var request = new StudyRoomUpdateRequest("새 이름", "새 설명");

        assertError(ErrorCode.ROOM_OWNER_ONLY,
                () -> service.update(ROOM_ID, otherId, request));
        verify(room, never()).update(any(), any());
    }

    @Test
    @DisplayName("다른 가입자가 남아 있으면 폐쇄할 수 없다")
    void close_hasOtherMembers() {
        lockedMember(ownerId, owner);

        activeLockedRoom();
        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);
        when(roomMemberRepository.countByRoomId(ROOM_ID)).thenReturn(2L);

        assertError(ErrorCode.ROOM_HAS_MEMBERS, () -> service.close(ROOM_ID, ownerId));
        verify(room, never()).close();
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("방장이 공부 중이면 방을 폐쇄하거나 접근 권한 회수 이벤트를 발행할 수 없다")
    void close_activeSessionExists_doesNotPublishEvent() {
        lockedMember(ownerId, owner);
        activeLockedRoom();

        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);
        when(roomMemberRepository.countByRoomId(ROOM_ID)).thenReturn(1L);
        when(sessionRepository.existsByMemberIdAndStatusIn(eq(ownerId), any()))
                .thenReturn(true);

        assertError(ErrorCode.ACTIVE_SESSION_EXISTS, () -> service.close(ROOM_ID, ownerId));

        verify(room, never()).close();
        verify(roomMemberRepository, never()).delete(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("방 폐쇄 시 방장의 소속 관계도 삭제한다")
    void close_success() {
        // given
        lockedMember(ownerId, owner);
        activeLockedRoom();

        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);

        when(roomMemberRepository.countByRoomId(ROOM_ID))
                .thenReturn(1L);

        StudyRoomMember membership =
                mock(StudyRoomMember.class);

        when(roomMemberRepository.findByRoomIdAndMemberId(
                ROOM_ID, ownerId
        )).thenReturn(Optional.of(membership));

        // when
        service.close(ROOM_ID, ownerId);

        // then
        verify(room).close();
        verify(roomMemberRepository).delete(membership);
        verify(eventPublisher).publishEvent(
                new StudyRoomAccessRevokedEvent(ownerId)
        );
    }

    @Test
    @DisplayName("현재 소속된 스터디룸 ID를 반환한다")
    void getMyRoom_joined() {
        // given
        StudyRoomMember membership = mock(StudyRoomMember.class);

        when(roomMemberRepository.findByMemberId(otherId))
                .thenReturn(Optional.of(membership));

        when(membership.getRoom())
                .thenReturn(room);

        when(room.getId())
                .thenReturn(ROOM_ID);

        // when
        var response = service.getMyRoom(otherId);

        // then
        assertThat(response.roomId())
                .isEqualTo(ROOM_ID);

        verify(roomMemberRepository)
                .findByMemberId(otherId);
    }

    @Test
    @DisplayName("소속된 스터디룸이 없으면 roomId는 null이다")
    void getMyRoom_notJoined() {
        // given
        when(roomMemberRepository.findByMemberId(otherId))
                .thenReturn(Optional.empty());

        // when
        var response = service.getMyRoom(otherId);

        // then
        assertThat(response.roomId()).isNull();
    }

    private void lockedRoom() {
        when(roomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.of(room));
    }

    private void activeLockedRoom() {
        lockedRoom();
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);
    }

    private void lockedMember(UUID memberId, Member member) {
        when(memberRepository.findByIdForUpdate(memberId))
                .thenReturn(Optional.of(member));
    }

    private void assertError(ErrorCode expected, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(expected));
    }
}
