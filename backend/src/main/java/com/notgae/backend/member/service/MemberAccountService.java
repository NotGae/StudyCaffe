package com.notgae.backend.member.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.dto.MemberResponse;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.service.StudyRoomService;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.service.StudySessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MemberAccountService {

    private static final List<StudySessionStatus> ACTIVE_SESSION_STATUSES =
            List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED);

    private final MemberRepository memberRepository;
    private final StudySessionRepository sessionRepository;
    private final StudySessionService studySessionService;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomRepository roomRepository;
    private final StudyRoomService studyRoomService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional
    public MemberResponse updateNickname(UUID memberId, String rawName) {
        String normalized = rawName == null ? "" : rawName.trim();
        if (normalized.isEmpty() || normalized.length() > 30) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "닉네임은 공백을 제외하고 1~30자로 입력해 주세요."
            );
        }

        Member member = memberRepository.findByIdForUpdate(memberId)
                .filter(m -> !m.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        member.changeNickname(normalized);

        roomMemberRepository.findByMemberId(memberId)
                .ifPresent(membership -> eventPublisher.publishEvent(
                        new StudyRoomRosterChangedEvent(membership.getRoom().getId())
                ));

        return MemberResponse.from(member);
    }

    @Transactional
    public void withdraw(UUID memberId) {
        // 1. 회원 행 락 (Member -> StudyRoom 전역 락 순서 유지)
        Member member = memberRepository.findByIdForUpdate(memberId)
                .filter(m -> !m.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 진행 중/일시정지 공부 세션이 있으면 자동 정산 및 종료
        sessionRepository.findByMemberIdAndStatusIn(memberId, ACTIVE_SESSION_STATUSES)
                .ifPresent(activeSession -> studySessionService.finish(activeSession.getId(), memberId));

        // 3. 소속된 스터디룸 자동 정리 (일반 멤버=탈퇴, 단독 방장=폐쇄, 타 멤버 있는 방장=409 차단)
        StudyRoomMember membership = roomMemberRepository.findByMemberId(memberId).orElse(null);
        if (membership != null) {
            Long roomId = membership.getRoom().getId();
            StudyRoom room = roomRepository.findByIdForUpdate(roomId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
            if (room.isOwner(memberId)) {
                studyRoomService.close(roomId, memberId);
            } else {
                studyRoomService.leave(roomId, memberId);
            }
        }

        // 4. 개인정보 익명화 (Soft Delete) 및 소셜 유니크 해제
        member.withdraw(clock.instant());

        // 5. 커밋 후 열린 WebSocket 강제 종료
        eventPublisher.publishEvent(new StudyRoomAccessRevokedEvent(memberId));
    }
}
