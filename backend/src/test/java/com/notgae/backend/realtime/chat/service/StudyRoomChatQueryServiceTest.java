package com.notgae.backend.realtime.chat.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatMessageResponse;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;
import com.notgae.backend.studyroom.domain.StudyRoom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomChatQueryServiceTest {

    private static final Long ROOM_ID = 3L;
    private static final UUID MEMBER_ID = UUID.randomUUID();

    @Mock
    StudyRoomChatMessageRepository chatRepository;

    @Mock
    StudyRoomAuthorizationService authorizationService;

    @InjectMocks
    StudyRoomChatQueryService service;

    private StudyRoomChatMessage message(long id) {

        StudyRoomChatMessage message =
                mock(StudyRoomChatMessage.class);

        StudyRoom room = mock(StudyRoom.class);
        Member sender = mock(Member.class);

        when(message.getId()).thenReturn(id);
        when(message.getRoom()).thenReturn(room);
        when(message.getSender()).thenReturn(sender);

        when(room.getId()).thenReturn(ROOM_ID);
        when(sender.getId()).thenReturn(MEMBER_ID);
        when(sender.getName()).thenReturn("테스트 회원");

        when(message.getContent())
                .thenReturn("메시지-" + id);

        when(message.getCreatedAt())
                .thenReturn(
                        Instant.parse("2026-10-20T00:00:00Z")
                );

        return message;
    }

    @Test
    void firstPage_returnsChronologicalMessagesAndNextCursor() {

        // given: size=2 요청에 3개 반환
        var newest = message(105L);
        var older = message(104L);
        var extra = mock(StudyRoomChatMessage.class);

        when(chatRepository.findLatestByRoomId(
                eq(ROOM_ID), any(Pageable.class)
        )).thenReturn(List.of(newest, older, extra));

        // when
        var response = service.getHistory(
                ROOM_ID, MEMBER_ID, null, 2
        );

        // then: 화면 출력은 과거 -> 최신
        assertThat(response.messages())
                .extracting(StudyRoomChatMessageResponse::id)
                .containsExactly(104L, 105L);

        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextCursor()).isEqualTo(104L);

        verify(authorizationService)
                .verifyMembership(MEMBER_ID, ROOM_ID);

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(chatRepository).findLatestByRoomId(
                eq(ROOM_ID), captor.capture()
        );

        assertThat(captor.getValue().getPageNumber())
                .isZero();

        // size + 1
        assertThat(captor.getValue().getPageSize())
                .isEqualTo(3);
    }

    @Test
    void nextPage_usesCursorAndStopsAtEnd() {

        // given
        // Mock 메시지를 먼저 생성한다.
        StudyRoomChatMessage message103 = message(103L);
        StudyRoomChatMessage message102 = message(102L);

        // 다른 Stubbing이 끝난 후 Repository 설정
        when(chatRepository.findBeforeCursor(
                eq(ROOM_ID),
                eq(104L),
                any(Pageable.class)
        )).thenReturn(
                List.of(message103, message102)
        );

        // when
        var response = service.getHistory(
                ROOM_ID,
                MEMBER_ID,
                104L,
                2
        );

        // then
        assertThat(response.messages())
                .extracting(StudyRoomChatMessageResponse::id)
                .containsExactly(102L, 103L);

        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();

        verify(authorizationService)
                .verifyMembership(MEMBER_ID, ROOM_ID);

        verify(chatRepository).findBeforeCursor(
                eq(ROOM_ID),
                eq(104L),
                any(Pageable.class)
        );
    }

    @Test
    void emptyHistory_returnsEmptyResponse() {

        // Repository mock의 기본 List 반환값은
        // 명시적으로 빈 리스트를 설정한다.
        when(chatRepository.findLatestByRoomId(
                eq(ROOM_ID), any(Pageable.class)
        )).thenReturn(List.of());

        var response = service.getHistory(
                ROOM_ID, MEMBER_ID, null, 30
        );

        assertThat(response.messages()).isEmpty();
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();
    }

    @Test
    void otherRoomMember_cannotReadHistory() {

        doThrow(new AccessDeniedException("Not joined"))
                .when(authorizationService)
                .verifyMembership(MEMBER_ID, ROOM_ID);

        assertThatThrownBy(() ->
                service.getHistory(
                        ROOM_ID, MEMBER_ID, null, 30
                )
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(chatRepository);
    }

    @Test
    void invalidSize_isRejected() {

        assertThatThrownBy(() ->
                service.getHistory(
                        ROOM_ID, MEMBER_ID, null, 51
                )
        ).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(
                authorizationService,
                chatRepository
        );
    }

    @Test
    void invalidCursor_isRejected() {

        assertThatThrownBy(() ->
                service.getHistory(
                        ROOM_ID, MEMBER_ID, -1L, 30
                )
        ).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(
                authorizationService,
                chatRepository
        );
    }
}
