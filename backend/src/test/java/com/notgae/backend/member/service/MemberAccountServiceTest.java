package com.notgae.backend.member.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.dto.MemberResponse;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.service.StudyRoomService;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.service.StudySessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberAccountServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-20T09:00:00Z");

    @Mock
    private MemberRepository memberRepository;
    @Mock
    private StudySessionRepository sessionRepository;
    @Mock
    private StudySessionService studySessionService;
    @Mock
    private StudyRoomMemberRepository roomMemberRepository;
    @Mock
    private StudyRoomRepository roomRepository;
    @Mock
    private StudyRoomService studyRoomService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private MemberAccountService memberAccountService;

    @BeforeEach
    void setUp() {
        memberAccountService = new MemberAccountService(
                memberRepository,
                sessionRepository,
                studySessionService,
                roomMemberRepository,
                roomRepository,
                studyRoomService,
                eventPublisher,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void updateNicknameTrimsMarksCustomizedPreservesAcrossOAuthLoginAndPublishesRosterEvent() {
        UUID memberId = UUID.randomUUID();
        Member member = createMember(memberId, "naver-123");
        StudyRoom room = mock(StudyRoom.class);
        when(room.getId()).thenReturn(42L);
        StudyRoomMember membership = mock(StudyRoomMember.class);
        when(membership.getRoom()).thenReturn(room);

        when(memberRepository.findByIdForUpdate(memberId)).thenReturn(Optional.of(member));
        when(roomMemberRepository.findByMemberId(memberId)).thenReturn(Optional.of(membership));

        MemberResponse response = memberAccountService.updateNickname(memberId, "  열공모드  ");

        assertThat(response.name()).isEqualTo("열공모드");
        assertThat(member.isNicknameCustomized()).isTrue();

        // Subsequent OAuth login must NOT overwrite the custom nickname
        member.updateOAuthProfile("updated@example.com", "네이버원래별명", "https://img.example.com/new.png");
        assertThat(member.getName()).isEqualTo("열공모드");
        assertThat(member.getEmail()).isEqualTo("updated@example.com");
        assertThat(member.getProfileImage()).isEqualTo("https://img.example.com/new.png");

        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue())
                .isInstanceOf(StudyRoomRosterChangedEvent.class)
                .extracting(e -> ((StudyRoomRosterChangedEvent) e).roomId())
                .isEqualTo(42L);
    }

    @Test
    void updateNicknameRejectsBlankInput() {
        UUID memberId = UUID.randomUUID();
        assertThatThrownBy(() -> memberAccountService.updateNickname(memberId, "   "))
                .isInstanceOf(ResponseStatusException.class);
        verify(memberRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void withdrawFinishesActiveSessionLeavesRoomAnonymizesAndRevokesAccess() {
        UUID memberId = UUID.randomUUID();
        Member member = createMember(memberId, "naver-123");
        StudySession activeSession = mock(StudySession.class);
        when(activeSession.getId()).thenReturn(99L);

        StudyRoom room = mock(StudyRoom.class);
        when(room.getId()).thenReturn(10L);
        when(room.isOwner(memberId)).thenReturn(false);
        StudyRoomMember membership = mock(StudyRoomMember.class);
        when(membership.getRoom()).thenReturn(room);

        when(memberRepository.findByIdForUpdate(memberId)).thenReturn(Optional.of(member));
        when(sessionRepository.findByMemberIdAndStatusIn(eq(memberId), any())).thenReturn(Optional.of(activeSession));
        when(roomMemberRepository.findByMemberId(memberId)).thenReturn(Optional.of(membership));
        when(roomRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(room));

        memberAccountService.withdraw(memberId);

        verify(studySessionService).finish(99L, memberId);
        verify(studyRoomService).leave(10L, memberId);
        verify(studyRoomService, never()).close(any(), any());

        assertThat(member.isDeleted()).isTrue();
        assertThat(member.getDeletedAt()).isEqualTo(FIXED_NOW);
        assertThat(member.getEmail()).isEqualTo("deleted-" + memberId + "@deleted.local");
        assertThat(member.getName()).isEqualTo("탈퇴한 사용자");
        assertThat(member.getProfileImage()).isNull();
        assertThat(member.getProviderId()).isEqualTo("deleted:" + memberId);

        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue())
                .isInstanceOf(StudyRoomAccessRevokedEvent.class)
                .extracting(e -> ((StudyRoomAccessRevokedEvent) e).memberId())
                .isEqualTo(memberId);
    }

    @Test
    void withdrawClosesRoomWhenMemberIsSoleOwner() {
        UUID memberId = UUID.randomUUID();
        Member member = createMember(memberId, "google-456");

        StudyRoom room = mock(StudyRoom.class);
        when(room.getId()).thenReturn(20L);
        when(room.isOwner(memberId)).thenReturn(true);
        StudyRoomMember membership = mock(StudyRoomMember.class);
        when(membership.getRoom()).thenReturn(room);

        when(memberRepository.findByIdForUpdate(memberId)).thenReturn(Optional.of(member));
        when(sessionRepository.findByMemberIdAndStatusIn(eq(memberId), any())).thenReturn(Optional.empty());
        when(roomMemberRepository.findByMemberId(memberId)).thenReturn(Optional.of(membership));
        when(roomRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(room));

        memberAccountService.withdraw(memberId);

        verify(studyRoomService).close(20L, memberId);
        verify(studyRoomService, never()).leave(any(), any());
        assertThat(member.isDeleted()).isTrue();
    }

    @Test
    void withdrawPropagatesRoomHasMembersAndDoesNotAnonymizeWhenOwnerHasOtherMembers() {
        UUID memberId = UUID.randomUUID();
        Member member = createMember(memberId, "google-789");

        StudyRoom room = mock(StudyRoom.class);
        when(room.getId()).thenReturn(30L);
        when(room.isOwner(memberId)).thenReturn(true);
        StudyRoomMember membership = mock(StudyRoomMember.class);
        when(membership.getRoom()).thenReturn(room);

        when(memberRepository.findByIdForUpdate(memberId)).thenReturn(Optional.of(member));
        when(sessionRepository.findByMemberIdAndStatusIn(eq(memberId), any())).thenReturn(Optional.empty());
        when(roomMemberRepository.findByMemberId(memberId)).thenReturn(Optional.of(membership));
        when(roomRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(room));
        doThrow(new BusinessException(ErrorCode.ROOM_HAS_MEMBERS))
                .when(studyRoomService).close(30L, memberId);

        assertThatThrownBy(() -> memberAccountService.withdraw(memberId))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ROOM_HAS_MEMBERS);

        assertThat(member.isDeleted()).isFalse();
        verify(eventPublisher, never()).publishEvent(any());
    }

    private Member createMember(UUID id, String providerId) {
        Member member = Member.createOAuthMember(
                "user@example.com",
                "기존닉네임",
                "https://img.example.com/old.png",
                OAuthProvider.NAVER,
                providerId
        );
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
