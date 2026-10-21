package com.notgae.backend.realtime.chat.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.event.StudyRoomChatSentEvent;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomChatServiceTest {

    @Mock MemberRepository memberRepository;
    @Mock StudyRoomRepository roomRepository;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudyRoomChatMessageRepository chatRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock Clock clock;

    @Mock Member member;
    @Mock StudyRoom room;

    @InjectMocks StudyRoomChatService service;

    private UUID memberId;
    private static final Long ROOM_ID = 3L;

    @BeforeEach
    void setUp() {
        memberId = UUID.randomUUID();
    }

    private void validMembership() {

        when(memberRepository.findByIdForUpdate(memberId))
                .thenReturn(Optional.of(member));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(room.getStatus())
                .thenReturn(StudyRoomStatus.ACTIVE);

        when(roomMemberRepository.existsByRoomIdAndMemberId(
                ROOM_ID, memberId
        )).thenReturn(true);
    }

    @Test
    void send_success_savesAndPublishesEvent() {

        // given
        validMembership();

        when(member.getId()).thenReturn(memberId);
        when(member.getName()).thenReturn("테스트 회원");
        when(room.getId()).thenReturn(ROOM_ID);

        Instant now = Instant.parse(
                "2026-10-19T09:00:00Z"
        );

        when(clock.instant()).thenReturn(now);

        when(chatRepository.saveAndFlush(
                any(StudyRoomChatMessage.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        // when
        service.send(
                ROOM_ID,
                memberId,
                "  안녕하세요!  "
        );

        // then
        ArgumentCaptor<StudyRoomChatMessage> savedCaptor =
                ArgumentCaptor.forClass(
                        StudyRoomChatMessage.class
                );

        verify(chatRepository).saveAndFlush(
                savedCaptor.capture()
        );

        StudyRoomChatMessage saved =
                savedCaptor.getValue();

        assertThat(saved.getContent())
                .isEqualTo("안녕하세요!");

        assertThat(saved.getCreatedAt())
                .isEqualTo(now);

        ArgumentCaptor<StudyRoomChatSentEvent> eventCaptor =
                ArgumentCaptor.forClass(
                        StudyRoomChatSentEvent.class
                );

        verify(eventPublisher).publishEvent(
                eventCaptor.capture()
        );

        StudyRoomChatSentEvent event =
                eventCaptor.getValue();

        assertThat(event.roomId()).isEqualTo(ROOM_ID);
        assertThat(event.message().content())
                .isEqualTo("안녕하세요!");
        assertThat(event.message().senderId())
                .isEqualTo(memberId);
        assertThat(event.message().senderName())
                .isEqualTo("테스트 회원");
    }

    @Test
    void send_notJoined_isRejected() {

        // given
        when(memberRepository.findByIdForUpdate(memberId))
                .thenReturn(Optional.of(member));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(room.getStatus())
                .thenReturn(StudyRoomStatus.ACTIVE);

        // when & then
        assertThatThrownBy(() ->
                service.send(
                        ROOM_ID,
                        memberId,
                        "권한 없는 채팅"
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_NOT_JOINED)
        );

        verifyNoInteractions(
                chatRepository,
                eventPublisher
        );
    }

    @Test
    void send_closedRoom_isRejected() {

        when(memberRepository.findByIdForUpdate(memberId))
                .thenReturn(Optional.of(member));

        when(roomRepository.findByIdForUpdate(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(room.getStatus())
                .thenReturn(StudyRoomStatus.CLOSED);

        assertThatThrownBy(() ->
                service.send(
                        ROOM_ID,
                        memberId,
                        "폐쇄된 방에 채팅"
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_NOT_ACTIVE)
        );

        verifyNoInteractions(
                chatRepository,
                eventPublisher
        );
    }

    @Test
    void send_blankContent_isRejected() {

        assertThatThrownBy(() ->
                service.send(
                        ROOM_ID,
                        memberId,
                        "    "
                )
        ).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(
                memberRepository,
                roomRepository,
                chatRepository,
                eventPublisher
        );
    }

    @Test
    void send_tooLongContent_isRejected() {

        String content = "가".repeat(501);

        assertThatThrownBy(() ->
                service.send(
                        ROOM_ID,
                        memberId,
                        content
                )
        ).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(
                chatRepository,
                eventPublisher
        );
    }
}
