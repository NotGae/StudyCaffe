package com.notgae.backend.studysession.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.StudySessionResponse;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StudySessionHistoryServiceTest {
    private final StudySessionRepository sessions = mock(StudySessionRepository.class);
    private final StudySessionSegmentRepository sessionSegments = mock(StudySessionSegmentRepository.class);
    private final StudyRoomRepository rooms = mock(StudyRoomRepository.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final StudyRoomMemberRepository roomMembers = mock(StudyRoomMemberRepository.class);
    private final MemberRepository members = mock(MemberRepository.class);
    private final Instant now = Instant.parse("2026-10-15T08:00:00Z");
    private final StudySessionService service = new StudySessionService(
            sessions, sessionSegments, rooms, roomMembers, members, Clock.fixed(now, ZoneOffset.UTC), eventPublisher);

    @Test
    void completedHistory_mapsOnlyRequestedPage() {
        UUID memberId = UUID.randomUUID();
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(memberId);
        StudyRoom room = mock(StudyRoom.class);
        when(room.getId()).thenReturn(7L);

        StudySession completed = StudySession.builder()
                .member(member)
                .room(room)
                .now(now.minusSeconds(3600))
                .build();
        completed.finish(now.minusSeconds(600));
        var pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "startedAt"));
        when(sessions.findByMemberIdAndStatus(memberId, StudySessionStatus.COMPLETED, pageable))
                .thenReturn(new PageImpl<>(List.of(completed), pageable, 1));

        var result = service.getCompleted(memberId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        StudySessionResponse row = result.getContent().getFirst();
        assertThat(row.status()).isEqualTo(StudySessionStatus.COMPLETED);
        assertThat(row.roomId()).isEqualTo(7L);
        assertThat(row.memberId()).isEqualTo(memberId);
        assertThat(row.currentStudySeconds()).isEqualTo(3000);
        verify(sessions).findByMemberIdAndStatus(memberId, StudySessionStatus.COMPLETED, pageable);
    }

    @Test
    void completedHistory_returnsEmptyPage() {
        UUID memberId = UUID.randomUUID();
        var pageable = PageRequest.of(0, 20);
        when(sessions.findByMemberIdAndStatus(memberId, StudySessionStatus.COMPLETED, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        assertThat(service.getCompleted(memberId, pageable).isEmpty()).isTrue();
    }
}
