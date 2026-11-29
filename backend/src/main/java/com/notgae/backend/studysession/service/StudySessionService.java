package com.notgae.backend.studysession.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.studystatus.dto.RoomMemberStudyStatus;
import com.notgae.backend.realtime.studystatus.event.RoomStudyStatusChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.StudySessionResponse;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudySessionService {
    private static final List<StudySessionStatus> ACTIVE_STATUSES =
            List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED);

    private final StudySessionRepository sessionRepository;
    private final StudySessionSegmentRepository segmentRepository;
    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public StudySessionResponse start(Long roomId, UUID memberId) {
        return start(roomId, memberId, null);
    }

    @Transactional
    public StudySessionResponse start(Long roomId, UUID memberId, String subject) {
        // Serialize concurrent 'start' requests for the same member.
        Member member = memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        StudyRoom room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }

        if (!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId)) {
            throw new BusinessException(ErrorCode.ROOM_NOT_JOINED);
        }

        if (sessionRepository.existsByMemberIdAndStatusIn(memberId, ACTIVE_STATUSES)) {
            throw new BusinessException(ErrorCode.SESSION_ALREADY_ACTIVE);
        }

        Instant now = clock.instant();
        StudySession session = StudySession.builder()
                .member(member)
                .room(room)
                .now(now)
                .subject(subject)
                .build();

        sessionRepository.save(session);
        return publishAndReturn(session, now);
    }

    @Transactional
    public StudySessionResponse pause(
            Long sessionId,
            UUID memberId
    ) {
        StudySession session = getOwnedSession(sessionId, memberId);

        if (session.getStatus() != StudySessionStatus.STUDYING) {
            throw new BusinessException(ErrorCode.SESSION_INVALID_STATE);
        }

        Instant now = clock.instant();
        Instant startedAt = session.getLastResumedAt();

        session.pause(now);

        saveSegment(session, startedAt, now);

        return publishAndReturn(session, now);
    }

    @Transactional
    public StudySessionResponse resume(Long sessionId, UUID memberId) {
        StudySession session = getOwnedSession(sessionId, memberId);
        if (session.getStatus() != StudySessionStatus.PAUSED) {
            throw new BusinessException(ErrorCode.SESSION_INVALID_STATE);
        }

        Instant now = clock.instant();
        session.resume(now);
        return publishAndReturn(session, now);
    }

    @Transactional
    public StudySessionResponse finish(
            Long sessionId,
            UUID memberId
    ) {
        StudySession session = getOwnedSession(sessionId, memberId);

        if (session.getStatus() == StudySessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.SESSION_INVALID_STATE);
        }

        boolean wasStudying =
                session.getStatus() == StudySessionStatus.STUDYING;

        Instant startedAt = session.getLastResumedAt();
        Instant now = clock.instant();

        session.finish(now);

        if (wasStudying) {
            saveSegment(session, startedAt, now);
        }

        return publishAndReturn(session, now);
    }

    public StudySessionResponse getActive(UUID memberId) {
        StudySession session = sessionRepository
                .findByMemberIdAndStatusIn(memberId, ACTIVE_STATUSES)
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_NOT_FOUND));

        return StudySessionResponse.from(session, clock.instant());
    }

    public Page<StudySessionResponse> getCompleted(UUID memberId, Pageable pageable) {
        Instant now = clock.instant();
        return sessionRepository
                .findByMemberIdAndStatus(memberId, StudySessionStatus.COMPLETED, pageable)
                .map(session -> StudySessionResponse.from(session, now));
    }


    private void saveSegment(
            StudySession session,
            Instant startedAt,
            Instant endedAt
    ) {
        // 누적 시간이 증가하지 않는 짧은 구간은 저장하지 않는다.
        if (Duration.between(startedAt, endedAt).getSeconds() <= 0) {
            return;
        }

        segmentRepository.save(
                StudySessionSegment.of(
                        session,
                        startedAt,
                        endedAt
                )
        );
    }

    private StudySession getOwnedSession(
            Long sessionId,
            UUID memberId
    ) {

        // 기존 강퇴/가입/탈퇴와 동일한 회원 행 잠금
        memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.MEMBER_NOT_FOUND
                        )
                );

        StudySession session = sessionRepository
                .findById(sessionId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.SESSION_NOT_FOUND
                        )
                );

        if (!session.getMember().getId().equals(memberId)) {
            throw new BusinessException(
                    ErrorCode.SESSION_ACCESS_DENIED
            );
        }

        return session;
    }

    private StudySessionResponse publishAndReturn(
            StudySession session,
            Instant now
    ) {
        StudySessionResponse response =
                StudySessionResponse.from(session, now);

        eventPublisher.publishEvent(
                new RoomStudyStatusChangedEvent(
                        response.roomId(),
                        now,
                        RoomMemberStudyStatus.from(response)
                )
        );

        return response;
    }
}
