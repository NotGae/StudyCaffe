package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomMemberQueryServiceTest {

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    StudyRoomMemberRepository roomMemberRepository;

    @InjectMocks
    StudyRoomMemberQueryService service;

    private static final Long ROOM_ID = 3L;

    private UUID memberId;
    private StudyRoom room;

    @BeforeEach
    void setUp() {
        memberId = UUID.randomUUID();
        room = mock(StudyRoom.class);
    }

    @Test
    void joinedMember_canViewMembers() {

        Member member = mock(Member.class);
        StudyRoomMember membership =
                mock(StudyRoomMember.class);

        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(room.getStatus())
                .thenReturn(StudyRoomStatus.ACTIVE);

        when(roomMemberRepository
                .existsByRoomIdAndMemberId(
                        ROOM_ID, memberId
                ))
                .thenReturn(true);

        when(roomMemberRepository
                .findAllWithMemberByRoomId(ROOM_ID))
                .thenReturn(List.of(membership));

        when(membership.getMember())
                .thenReturn(member);

        when(member.getId()).thenReturn(memberId);
        when(member.getName()).thenReturn("테스트 회원");

        var response = service.getMembers(
                ROOM_ID,
                memberId
        );

        assertThat(response.roomId()).isEqualTo(ROOM_ID);
        assertThat(response.members()).hasSize(1);

        assertThat(response.members().get(0).memberId())
                .isEqualTo(memberId);

        assertThat(response.members().get(0).name())
                .isEqualTo("테스트 회원");
    }

    @Test
    void notJoinedMember_cannotViewMembers() {

        when(roomRepository.findById(ROOM_ID))
                .thenReturn(Optional.of(room));

        when(room.getStatus())
                .thenReturn(StudyRoomStatus.ACTIVE);

        assertThatThrownBy(() ->
                service.getMembers(
                        ROOM_ID,
                        memberId
                )
        ).isInstanceOfSatisfying(
                BusinessException.class,
                ex -> assertThat(ex.getErrorCode())
                        .isEqualTo(ErrorCode.ROOM_NOT_JOINED)
        );

        verify(roomMemberRepository, never())
                .findAllWithMemberByRoomId(ROOM_ID);
    }
}