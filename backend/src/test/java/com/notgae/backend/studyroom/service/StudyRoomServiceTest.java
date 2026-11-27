package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomPasswordChangeRequest;
import com.notgae.backend.studyroom.dto.StudyRoomUpdateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomVisibilityChangeRequest;
import com.notgae.backend.studyroom.repository.StudyRoomBanRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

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
    @Mock StudyRoomPlaylistItemRepository playlistRepository;
    @Mock StudyRoomBanRepository banRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock PasswordEncoder passwordEncoder;
    @Mock RoomJoinAttemptLimiter joinAttemptLimiter;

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
        lenient().when(room.getVisibility())
                .thenReturn(StudyRoomVisibility.PUBLIC);
        lenient().when(room.isPublic())
                .thenAnswer(invocation ->
                        room.getVisibility() == StudyRoomVisibility.PUBLIC
                );
        lenient().when(room.isPrivate())
                .thenAnswer(invocation ->
                        room.getVisibility() == StudyRoomVisibility.PRIVATE
                );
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

    @Test
    @DisplayName("기존 생성 요청은 PUBLIC 스터디룸을 생성한다")
    void create_defaultPublicRoom() {

        // given
        lockedMember(ownerId, owner);

        when(roomMemberRepository.findByMemberId(ownerId))
                .thenReturn(Optional.empty());

        var request = new StudyRoomCreateRequest(
                "공개 스터디룸",
                "공개방 테스트",
                5
        );

        // when
        service.create(ownerId, request);

        // then
        ArgumentCaptor<StudyRoom> captor =
                ArgumentCaptor.forClass(StudyRoom.class);

        verify(roomRepository).save(captor.capture());

        StudyRoom saved = captor.getValue();

        assertThat(saved.getVisibility())
                .isEqualTo(StudyRoomVisibility.PUBLIC);

        assertThat(saved.getPasswordHash()).isNull();

        verifyNoInteractions(passwordEncoder);

        verify(roomMemberRepository)
                .save(any(StudyRoomMember.class));
    }

    @Test
    @DisplayName("비공개방은 인코딩된 비밀번호 해시를 저장한다")
    void create_privateRoomWithEncodedPassword() {

        // given
        lockedMember(ownerId, owner);

        when(roomMemberRepository.findByMemberId(ownerId))
                .thenReturn(Optional.empty());

        String rawPassword = "MyRoom2026!";
        String encodedPassword = "encoded-for-test";

        when(passwordEncoder.encode(rawPassword))
                .thenReturn(encodedPassword);

        var request = new StudyRoomCreateRequest(
                "비공개 스터디룸",
                "비공개방 테스트",
                5,
                StudyRoomVisibility.PRIVATE,
                rawPassword
        );

        // when
        service.create(ownerId, request);

        // then
        ArgumentCaptor<StudyRoom> captor =
                ArgumentCaptor.forClass(StudyRoom.class);

        verify(roomRepository).save(captor.capture());

        StudyRoom saved = captor.getValue();

        assertThat(saved.getVisibility())
                .isEqualTo(StudyRoomVisibility.PRIVATE);

        assertThat(saved.getPasswordHash())
                .isEqualTo(encodedPassword)
                .isNotEqualTo(rawPassword);

        verify(passwordEncoder).encode(rawPassword);

        verify(roomMemberRepository)
                .save(any(StudyRoomMember.class));
    }

    @Test
    @DisplayName("비공개방 비밀번호가 없으면 생성할 수 없다")
    void create_privateRoomWithoutPassword_denied() {

        var request = new StudyRoomCreateRequest(
                "비공개방",
                "비밀번호 없음",
                5,
                StudyRoomVisibility.PRIVATE,
                null
        );

        assertThatThrownBy(() ->
                service.create(ownerId, request)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(400)
        );

        verifyNoInteractions(passwordEncoder);
        verify(roomRepository, never()).save(any());
    }

    @Test
    @DisplayName("비밀번호가 너무 짧으면 생성할 수 없다")
    void create_privateRoomWithShortPassword_denied() {

        var request = new StudyRoomCreateRequest(
                "비공개방",
                "짧은 비밀번호",
                5,
                StudyRoomVisibility.PRIVATE,
                "123"
        );

        assertThatThrownBy(() ->
                service.create(ownerId, request)
        ).isInstanceOf(ResponseStatusException.class);

        verifyNoInteractions(passwordEncoder);
        verify(roomRepository, never()).save(any());
    }

    @Test
    @DisplayName("BCrypt 최대 입력 길이를 초과하면 거부한다")
    void create_passwordExceeds72Bytes_denied() {

        String password = "a".repeat(73);

        var request = new StudyRoomCreateRequest(
                "비공개방",
                "긴 비밀번호",
                5,
                StudyRoomVisibility.PRIVATE,
                password
        );

        assertThatThrownBy(() ->
                service.create(ownerId, request)
        ).isInstanceOf(ResponseStatusException.class);

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("공개방은 의미 있는 비밀번호를 받을 수 없다")
    void create_publicRoomWithPassword_denied() {

        var request = new StudyRoomCreateRequest(
                "공개방",
                "비밀번호가 있으면 안 됨",
                5,
                StudyRoomVisibility.PUBLIC,
                "MyRoom2026!"
        );

        assertThatThrownBy(() ->
                service.create(ownerId, request)
        ).isInstanceOf(ResponseStatusException.class);

        verify(roomRepository, never()).save(any());
    }

    @Test
    @DisplayName("비공개방은 기존 가입 메서드로 비밀번호 없이 가입할 수 없다")
    void join_privateRoom_withoutPassword_denied() {

        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getVisibility())
                .thenReturn(StudyRoomVisibility.PRIVATE);

        assertThatThrownBy(() ->
                service.join(ROOM_ID, otherId)
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(403)
        );

        verify(roomMemberRepository, never()).save(any());
    }

    @Test
    @DisplayName("비공개방은 올바른 비밀번호로 가입한다")
    void join_privateRoom_correctPassword() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getVisibility())
                .thenReturn(StudyRoomVisibility.PRIVATE);

        when(room.getPasswordHash())
                .thenReturn("stored-hash");

        when(passwordEncoder.matches(
                "MyRoom2026!",
                "stored-hash"
        )).thenReturn(true);

        // 가입 성공 후 Response DTO 생성에 필요한 값
        when(room.getCapacity()).thenReturn(5);
        when(room.getId()).thenReturn(ROOM_ID);
        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);

        when(roomMemberRepository.countByRoomId(ROOM_ID))
                .thenReturn(1L);

        // when
        var response = service.join(
                ROOM_ID,
                otherId,
                "MyRoom2026!"
        );

        // then
        assertThat(response.memberCount()).isEqualTo(2L);

        verify(passwordEncoder).matches(
                "MyRoom2026!",
                "stored-hash"
        );

        verify(roomMemberRepository)
                .save(any(StudyRoomMember.class));
        verify(joinAttemptLimiter)
                .acquire(otherId, ROOM_ID);
    }

    @Test
    @DisplayName("비공개방 비밀번호가 틀리면 가입을 거부한다")
    void join_privateRoom_wrongPassword() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getVisibility())
                .thenReturn(StudyRoomVisibility.PRIVATE);

        when(room.getPasswordHash())
                .thenReturn("stored-hash");

        when(passwordEncoder.matches(
                "WrongPassword!",
                "stored-hash"
        )).thenReturn(false);

        // when & then
        assertThatThrownBy(() ->
                service.join(
                        ROOM_ID,
                        otherId,
                        "WrongPassword!"
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(403)
        );

        verify(passwordEncoder).matches(
                "WrongPassword!",
                "stored-hash"
        );

        verify(roomMemberRepository, never())
                .save(any());
    }

    @Test
    @DisplayName("비공개방은 비밀번호 없이 가입할 수 없다")
    void join_privateRoom_missingPassword() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getVisibility())
                .thenReturn(StudyRoomVisibility.PRIVATE);

        // when & then
        assertThatThrownBy(() ->
                service.join(
                        ROOM_ID,
                        otherId,
                        null
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(403)
        );

        verifyNoInteractions(passwordEncoder);

        verify(roomMemberRepository, never())
                .save(any());
    }

    @Test
    @DisplayName("공개방은 기존 가입 API를 그대로 사용한다")
    void join_publicRoom_withoutPassword() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getCapacity()).thenReturn(5);
        when(room.getId()).thenReturn(ROOM_ID);
        when(room.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(ownerId);

        when(roomMemberRepository.countByRoomId(ROOM_ID))
                .thenReturn(1L);

        // when: 기존 2개 인수 메서드
        var response = service.join(
                ROOM_ID,
                otherId
        );

        // then
        assertThat(response.memberCount()).isEqualTo(2L);

        verifyNoInteractions(passwordEncoder);

        verify(roomMemberRepository)
                .save(any(StudyRoomMember.class));
        verifyNoInteractions(joinAttemptLimiter);
    }

    @Test
    @DisplayName("비공개방 가입 시도 제한 초과 시 429를 반환한다")
    void join_privateRoom_rateLimited() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(room.getVisibility())
                .thenReturn(StudyRoomVisibility.PRIVATE);

        doThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS
        )).when(joinAttemptLimiter)
                .acquire(otherId, ROOM_ID);

        // when & then
        assertThatThrownBy(() ->
                service.join(
                        ROOM_ID,
                        otherId,
                        "MyRoom2026!"
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(429)
        );

        // 제한에 걸리면 BCrypt 검증조차 수행하지 않는다.
        verifyNoInteractions(passwordEncoder);

        // 가입 관계 역시 생성되지 않는다.
        verify(roomMemberRepository, never())
                .save(any());
    }

    @Test
    @DisplayName("방장은 공개방을 비공개방으로 변경할 수 있다")
    void changeVisibility_publicToPrivate_success() {

        // given
        StudyRoom actual = actualRoom(
                StudyRoomVisibility.PUBLIC
        );

        lenient().when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(actual));
        lenient().when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(actual));

        when(owner.getId()).thenReturn(ownerId);

        when(passwordEncoder.encode("MyRoom2026!"))
                .thenReturn("new-encoded-hash");

        when(roomMemberRepository.countByRoomId(ROOM_ID))
                .thenReturn(1L);

        var request = new StudyRoomVisibilityChangeRequest(
                StudyRoomVisibility.PRIVATE,
                "MyRoom2026!"
        );

        // when
        var response = service.changeVisibility(
                ROOM_ID,
                ownerId,
                request
        );

        // then
        assertThat(actual.isPrivate()).isTrue();

        assertThat(actual.getPasswordHash())
                .isEqualTo("new-encoded-hash");

        assertThat(response.visibility())
                .isEqualTo(StudyRoomVisibility.PRIVATE);

        assertThat(response.passwordRequired()).isTrue();

        verify(passwordEncoder)
                .encode("MyRoom2026!");

        // 기존 회원은 제거하지 않음
        verify(roomMemberRepository, never())
                .delete(any());
    }

    @Test
    @DisplayName("방장은 비공개방을 공개방으로 변경할 수 있다")
    void changeVisibility_privateToPublic_success() {

        StudyRoom actual = actualRoom(
                StudyRoomVisibility.PRIVATE
        );

        lenient().when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(actual));
        lenient().when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(actual));

        when(owner.getId()).thenReturn(ownerId);

        when(roomMemberRepository.countByRoomId(ROOM_ID))
                .thenReturn(1L);

        var request = new StudyRoomVisibilityChangeRequest(
                StudyRoomVisibility.PUBLIC,
                null
        );

        var response = service.changeVisibility(
                ROOM_ID,
                ownerId,
                request
        );

        assertThat(actual.isPublic()).isTrue();

        // 공개방으로 전환하면 비밀번호 해시 삭제
        assertThat(actual.getPasswordHash()).isNull();

        assertThat(response.passwordRequired()).isFalse();

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("방장은 비공개방 비밀번호를 변경할 수 있다")
    void changePassword_success() {

        StudyRoom actual = actualRoom(
                StudyRoomVisibility.PRIVATE
        );

        lenient().when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(actual));
        lenient().when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(actual));

        when(owner.getId()).thenReturn(ownerId);

        when(passwordEncoder.encode("NewRoom2026!"))
                .thenReturn("new-password-hash");

        var request = new StudyRoomPasswordChangeRequest(
                "NewRoom2026!"
        );

        service.changePassword(
                ROOM_ID,
                ownerId,
                request
        );

        assertThat(actual.getPasswordHash())
                .isEqualTo("new-password-hash");

        assertThat(actual.isPrivate()).isTrue();

        verify(passwordEncoder)
                .encode("NewRoom2026!");
    }

    @Test
    @DisplayName("일반 회원은 공개 범위를 변경할 수 없다")
    void changeVisibility_nonOwner_denied() {

        StudyRoom actual = actualRoom(
                StudyRoomVisibility.PUBLIC
        );

        lenient().when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(actual));
        lenient().when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(actual));

        when(owner.getId()).thenReturn(ownerId);

        var request = new StudyRoomVisibilityChangeRequest(
                StudyRoomVisibility.PRIVATE,
                "MyRoom2026!"
        );

        assertError(
                ErrorCode.ROOM_OWNER_ONLY,
                () -> service.changeVisibility(
                        ROOM_ID,
                        otherId,
                        request
                )
        );

        assertThat(actual.isPublic()).isTrue();

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("밴된 회원은 비밀번호 검사 전 가입이 차단된다")
    void join_bannedMember_denied() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        when(banRepository.existsByRoom_IdAndMember_Id(
                ROOM_ID, otherId
        )).thenReturn(true);

        // when & then
        assertThatThrownBy(() ->
                service.join(
                        ROOM_ID,
                        otherId,
                        "MyRoom2026!"
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode().value())
                        .isEqualTo(403)
        );

        // 밴된 회원은 비밀번호 검증조차 하지 않음
        verifyNoInteractions(passwordEncoder);
        verifyNoInteractions(joinAttemptLimiter);

        // 가입 관계 저장 금지
        verify(roomMemberRepository, never())
                .save(any());
    }

    @Test
    @DisplayName("다른 스터디룸에서 밴된 회원도 현재 방에는 가입할 수 있다")
    void join_bannedInOtherRoom() {

        // given
        Member otherMember = mock(Member.class);

        lockedMember(otherId, otherMember);
        activeLockedRoom();

        Long bannedRoomId = 99L;

        // 테스트 회원은 99번 방에서만 밴된 상태
        when(banRepository.existsByRoom_IdAndMember_Id(
                anyLong(),
                eq(otherId)
        )).thenAnswer(invocation -> {

            Long requestedRoomId =
                    invocation.getArgument(0, Long.class);

            return requestedRoomId.equals(bannedRoomId);
        });

        // 현재 가입할 방은 ROOM_ID = 1L
        when(room.getCapacity())
                .thenReturn(5);

        when(room.getId())
                .thenReturn(ROOM_ID);

        when(room.getOwner())
                .thenReturn(owner);

        when(owner.getId())
                .thenReturn(ownerId);

        when(roomMemberRepository.countByRoomId(ROOM_ID))
                .thenReturn(1L);

        // when
        var response = service.join(
                ROOM_ID,
                otherId
        );

        // then
        assertThat(response.memberCount())
                .isEqualTo(2L);

        // 현재 방의 밴 기록만 조회해야 함
        verify(banRepository)
                .existsByRoom_IdAndMember_Id(
                        ROOM_ID,
                        otherId
                );

        // 정상 가입
        verify(roomMemberRepository)
                .save(any(StudyRoomMember.class));

        // 공개방이므로 비밀번호 검증 불필요
        verifyNoInteractions(passwordEncoder);
        verifyNoInteractions(joinAttemptLimiter);
    }

    private void lockedRoom() {
        lenient().when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        lenient().when(roomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.of(room));
    }

    private void activeLockedRoom() {
        lockedRoom();
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);
    }

    private void lockedMember(UUID memberId, Member member) {
        lenient().when(memberRepository.existsById(memberId)).thenReturn(true);
        lenient().when(memberRepository.findByIdForUpdate(memberId)).thenReturn(Optional.of(member));
    }

    private void assertError(ErrorCode expected, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(expected));
    }

    private StudyRoom actualRoom(
            StudyRoomVisibility visibility
    ) {
        return StudyRoom.builder()
                .owner(owner)
                .name("테스트 스터디룸")
                .description("공개 범위 변경 테스트")
                .capacity(5)
                .visibility(visibility)
                .passwordHash(
                        visibility == StudyRoomVisibility.PRIVATE
                                ? "original-encoded-hash"
                                : null
                )
                .build();
    }
}
