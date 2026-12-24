package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyRoomGuestServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-24T01:00:00Z");

    @Mock
    private StudyRoomRepository roomRepository;
    @Mock
    private StudyRoomMemberRepository roomMemberRepository;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private GuestJoinAttemptLimiter guestJoinAttemptLimiter;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private CacheManager cacheManager;

    private StudyRoomGuestService guestService;

    @BeforeEach
    void setUp() {
        guestService = new StudyRoomGuestService(
                roomRepository,
                roomMemberRepository,
                memberRepository,
                passwordEncoder,
                guestJoinAttemptLimiter,
                eventPublisher,
                cacheManager,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                null
        );
    }

    @Test
    void joinAsGuestCreatesTemporaryGuestMemberAndJoinsAllowedPublicRoom() {
        StudyRoom room = createRoom(10L, true, StudyRoomVisibility.PUBLIC, null);
        when(roomRepository.findById(10L)).thenReturn(Optional.of(room));
        when(roomRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(room));
        when(roomMemberRepository.countByRoomId(10L)).thenReturn(2L);
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> {
            Member saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        StudyRoomGuestService.GuestJoinResult result =
                guestService.joinAsGuest(10L, "  열공게스트  ", null, "203.0.113.10");

        verify(guestJoinAttemptLimiter).acquire("203.0.113.10");
        assertThat(result.room().memberCount()).isEqualTo(3L);
        assertThat(result.room().allowGuests()).isTrue();
        assertThat(result.guest().getName()).isEqualTo("열공게스트");
        assertThat(result.guest().getRole()).isEqualTo(MemberRole.ROLE_GUEST);
        assertThat(result.guest().getProvider()).isEqualTo(OAuthProvider.GUEST);
        assertThat(result.guest().isGuest()).isTrue();

        verify(roomMemberRepository).save(any(StudyRoomMember.class));
        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue())
                .isInstanceOf(StudyRoomRosterChangedEvent.class)
                .extracting(e -> ((StudyRoomRosterChangedEvent) e).roomId())
                .isEqualTo(10L);
    }

    @Test
    void joinAsGuestRejectsRoomThatDisallowsGuests() {
        StudyRoom room = createRoom(11L, false, StudyRoomVisibility.PUBLIC, null);
        when(roomRepository.findById(11L)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> guestService.joinAsGuest(11L, "게스트", null, "203.0.113.11"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ROOM_GUEST_NOT_ALLOWED);

        verify(memberRepository, never()).save(any());
    }

    @Test
    void joinAsGuestRejectsWrongPasswordOnPrivateRoom() {
        StudyRoom room = createRoom(12L, true, StudyRoomVisibility.PRIVATE, "encoded-secret");
        when(roomRepository.findById(12L)).thenReturn(Optional.of(room));
        when(passwordEncoder.matches("wrong-pass", "encoded-secret")).thenReturn(false);

        assertThatThrownBy(() -> guestService.joinAsGuest(12L, "게스트", "wrong-pass", "203.0.113.12"))
                .isInstanceOf(ResponseStatusException.class);

        verify(roomRepository, never()).findByIdForUpdate(any());
        verify(memberRepository, never()).save(any());
    }

    @Test
    void cleanupGuestOnLogoutRemovesMembershipWithdrawsGuestAndRevokesAccess() {
        UUID guestId = UUID.randomUUID();
        Member guest = Member.createGuest("임시게스트");
        ReflectionTestUtils.setField(guest, "id", guestId);
        StudyRoom room = createRoom(15L, true, StudyRoomVisibility.PUBLIC, null);
        StudyRoomMember membership = StudyRoomMember.builder().room(room).member(guest).build();

        when(memberRepository.findByIdForUpdate(guestId)).thenReturn(Optional.of(guest));
        when(roomMemberRepository.findByMemberId(guestId)).thenReturn(Optional.of(membership));
        when(roomRepository.findByIdForUpdate(15L)).thenReturn(Optional.of(room));

        guestService.cleanupGuestOnLogout(guestId);

        verify(roomMemberRepository).delete(membership);
        assertThat(guest.isDeleted()).isTrue();
        assertThat(guest.getDeletedAt()).isEqualTo(FIXED_NOW);
        assertThat(guest.getName()).isEqualTo("탈퇴한 사용자");

        ArgumentCaptor<Object> events = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, times(2)).publishEvent(events.capture());
        assertThat(events.getAllValues())
                .anySatisfy(e -> assertThat(e).isInstanceOf(StudyRoomRosterChangedEvent.class))
                .anySatisfy(e -> assertThat(e).isInstanceOf(StudyRoomAccessRevokedEvent.class));
    }

    private StudyRoom createRoom(Long id, boolean allowGuests, StudyRoomVisibility visibility, String passwordHash) {
        Member owner = Member.createOAuthMember(
                "owner@example.com",
                "방장",
                null,
                OAuthProvider.GOOGLE,
                "google-owner"
        );
        ReflectionTestUtils.setField(owner, "id", UUID.randomUUID());

        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name("게스트 테스트 방")
                .description("설명")
                .capacity(10)
                .visibility(visibility)
                .passwordHash(passwordHash)
                .allowGuests(allowGuests)
                .build();
        ReflectionTestUtils.setField(room, "id", id);
        return room;
    }
}
