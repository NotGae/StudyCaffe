package com.notgae.backend.realtime.studystatus.service;

import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;
import com.notgae.backend.realtime.studystatus.dto.RoomMemberStudyStatus;
import com.notgae.backend.realtime.studystatus.dto.RoomStudyStatusSnapshot;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomStudyStatusQueryService {

    private static final List<StudySessionStatus> ACTIVE =
            List.of(
                    StudySessionStatus.STUDYING,
                    StudySessionStatus.PAUSED
            );

    private final StudyRoomAuthorizationService authorizationService;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudySessionRepository sessionRepository;
    private final Clock clock;

    public RoomStudyStatusSnapshot getSnapshot(
            Long roomId,
            UUID requesterId
    ) {

        // 1. 요청 회원이 해당 방 소속인지 확인
        authorizationService.verifyMembership(
                requesterId,
                roomId
        );

        // 2. 방에 가입된 모든 회원을 조회
        List<StudyRoomMember> memberships =
                roomMemberRepository
                        .findAllByRoomIdOrderByIdAsc(roomId);

        // 3. 방에 속한 활성 공부 세션을 일괄 조회
        List<StudySession> activeSessions =
                sessionRepository.findActiveByRoomId(
                        roomId,
                        ACTIVE
                );

        // 4. 회원 ID -> 활성 공부 상태 매핑
        Map<UUID, RoomMemberStudyStatus> activeByMember =
                new HashMap<>();

        for (StudySession session : activeSessions) {

            RoomMemberStudyStatus status =
                    RoomMemberStudyStatus.fromActiveSession(
                            session
                    );

            activeByMember.put(
                    status.memberId(),
                    status
            );
        }

        // 5. 현재 가입된 회원만 응답에 포함
        // 활성 세션이 없으면 IDLE
        List<RoomMemberStudyStatus> members =
                memberships.stream()
                        .map(membership -> {

                            UUID memberId =
                                    membership
                                            .getMember()
                                            .getId();

                            return activeByMember.getOrDefault(
                                    memberId,
                                    RoomMemberStudyStatus.idle(
                                            memberId
                                    )
                            );
                        })
                        .toList();

        return new RoomStudyStatusSnapshot(
                roomId,
                clock.instant(),
                members
        );
    }
}