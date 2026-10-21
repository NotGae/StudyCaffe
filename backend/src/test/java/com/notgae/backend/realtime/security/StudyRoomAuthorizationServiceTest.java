package com.notgae.backend.realtime.security;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomAuthorizationServiceTest {

    private StudyRoomRepository roomRepository;
    private StudyRoomMemberRepository memberRepository;
    private StudyRoomAuthorizationService service;

    private final UUID memberId = UUID.randomUUID();
    private final Long roomId = 3L;

    @BeforeEach
    void setUp() {
        roomRepository = mock(StudyRoomRepository.class);
        memberRepository = mock(StudyRoomMemberRepository.class);

        service = new StudyRoomAuthorizationService(
                roomRepository,
                memberRepository
        );
    }

    @Test
    void activeRoomMember_allowed() {
        StudyRoom room = mock(StudyRoom.class);

        when(roomRepository.findById(roomId))
                .thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);

        when(memberRepository.existsByRoomIdAndMemberId(
                roomId, memberId
        )).thenReturn(true);

        assertThatCode(
                () -> service.verifyMembership(memberId, roomId)
        ).doesNotThrowAnyException();
    }

    @Test
    void notJoined_denied() {
        StudyRoom room = mock(StudyRoom.class);

        when(roomRepository.findById(roomId))
                .thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.ACTIVE);

        // 기본 반환 false = 미가입 상태
        assertThatThrownBy(
                () -> service.verifyMembership(memberId, roomId)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void closedRoom_denied() {
        StudyRoom room = mock(StudyRoom.class);

        when(roomRepository.findById(roomId))
                .thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(StudyRoomStatus.CLOSED);

        assertThatThrownBy(
                () -> service.verifyMembership(memberId, roomId)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(memberRepository);
    }

    @Test
    void roomNotFound_denied() {
        when(roomRepository.findById(roomId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> service.verifyMembership(memberId, roomId)
        ).isInstanceOf(AccessDeniedException.class);
    }
}
