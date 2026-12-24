package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomBan;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.dto.StudyRoomBanListResponse;
import com.notgae.backend.studyroom.repository.StudyRoomBanRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyRoomModerationService {

    private static final List<StudySessionStatus> ACTIVE_STATUSES =
            List.of(
                    StudySessionStatus.STUDYING,
                    StudySessionStatus.PAUSED
            );

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final MemberRepository memberRepository;
    private final StudySessionRepository sessionRepository;
    private final StudySessionSegmentRepository segmentRepository;
    private final StudyRoomBanRepository banRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public void kick(
            Long roomId,
            UUID ownerId,
            UUID targetMemberId
    ) {

        // 1. 대상 회원 잠금
        // 기존 가입/탈퇴 로직과 잠금 순서를 통일한다.
        Member target = memberRepository.findByIdForUpdate(targetMemberId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.MEMBER_NOT_FOUND
                        )
                );

        // 2. 스터디룸 잠금
        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        // 3. 방장 권한 확인
        if (!room.isOwner(ownerId)) {
            throw new BusinessException(
                    ErrorCode.ROOM_OWNER_ONLY
            );
        }

        // 4. 활성 스터디룸인지 확인
        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_ACTIVE
            );
        }

        // 5. 방장은 강퇴할 수 없다.
        if (room.isOwner(targetMemberId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "스터디룸 방장은 강퇴할 수 없습니다."
            );
        }

        // 6. 가입 여부 확인 (중복 SELECT 제거)
        StudyRoomMember membership = roomMemberRepository
                .findByRoomIdAndMemberId(roomId, targetMemberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_JOINED)
                );

        // 7. 활성 세션 정산 + 가입 관계 제거 + AFTER_COMMIT 이벤트 발행
        evictJoinedMember(roomId, target, membership);
    }

    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public void ban(
            Long roomId,
            UUID ownerId,
            UUID targetMemberId
    ) {

        // 1. 대상 회원 잠금
        // 기존 가입/강퇴와 동일한 순서
        Member target = memberRepository
                .findByIdForUpdate(targetMemberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND)
                );

        // 2. 방 잠금
        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        // 3. 방장 권한 및 활성 상태 검사
        if (!room.isOwner(ownerId)) {
            throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY);
        }

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }

        // 4. 방장 본인 밴 금지
        if (ownerId.equals(targetMemberId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "방장은 자신을 차단할 수 없습니다."
            );
        }

        // 5. 중복 밴 금지
        if (banRepository.existsByRoom_IdAndMember_Id(
                roomId, targetMemberId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "이미 차단된 회원입니다."
            );
        }

        // 6. 밴 기록 생성
        StudyRoomBan ban = StudyRoomBan.of(
                room,
                target,
                room.getOwner()
        );

        banRepository.save(ban);

        // 7. 현재 방에 가입되어 있다면 강퇴
        roomMemberRepository
                .findByRoomIdAndMemberId(roomId, targetMemberId)
                .ifPresent(membership ->
                        evictJoinedMember(
                                roomId,
                                target,
                                membership
                        )
                );
    }

    @Transactional
    public void unban(
            Long roomId,
            UUID ownerId,
            UUID targetMemberId
    ) {

        // 가입 / 밴 요청과 동시 실행을 직렬화
        memberRepository.findByIdForUpdate(targetMemberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND)
                );

        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        if (!room.isOwner(ownerId)) {
            throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY);
        }

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }

        StudyRoomBan ban = banRepository
                .findByRoom_IdAndMember_Id(roomId, targetMemberId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "차단 기록이 존재하지 않습니다."
                        )
                );

        banRepository.delete(ban);
    }

    @Transactional(readOnly = true)
    public StudyRoomBanListResponse getBans(
            Long roomId,
            UUID ownerId
    ) {

        StudyRoom room = roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        if (!room.isOwner(ownerId)) {
            throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY);
        }

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }

        var members = banRepository.findAllForRoom(roomId)
                .stream()
                .map(ban -> new StudyRoomBanListResponse.BannedMember(
                        ban.getMember().getId(),
                        ban.getMember().getName(),
                        ban.getBannedAt()
                ))
                .toList();

        return new StudyRoomBanListResponse(roomId, members);
    }

    private void evictJoinedMember(
            Long roomId,
            Member target,
            StudyRoomMember membership
    ) {
        UUID targetMemberId = target.getId();

        // 활성 공부 세션이 있다면 누적 시간 정산 후 종료
        sessionRepository
                .findByMemberIdAndStatusIn(
                        targetMemberId,
                        ACTIVE_STATUSES
                )
                .ifPresent(session -> {

                    if (!session.getRoom().getId().equals(roomId)) {
                        throw new IllegalStateException(
                                "공부 세션의 스터디룸 정보가 일치하지 않습니다."
                        );
                    }

                    boolean wasStudying = session.getStatus() == StudySessionStatus.STUDYING;
                    Instant startedAt = session.getLastResumedAt();
                    Instant now = clock.instant();

                    session.finish(now);

                    // Keep the final interval in the same transaction as eviction.
                    // PAUSED sessions already recorded their last interval on pause.
                    if (wasStudying && Duration.between(startedAt, now).getSeconds() > 0) {
                        segmentRepository.save(StudySessionSegment.of(session, startedAt, now));
                    }
                });

        // 현재 스터디룸에서 소속 제거
        roomMemberRepository.delete(membership);

        // 게스트는 강퇴/차단 즉시 임시 계정 정리(Soft Delete + 익명화)
        if (target.isGuest() && !target.isDeleted()) {
            target.withdraw(clock.instant());
        }

        eventPublisher.publishEvent(
                new StudyRoomRosterChangedEvent(roomId)
        );

        // 기존 AFTER_COMMIT WebSocket 접근 권한 회수
        eventPublisher.publishEvent(
                new StudyRoomAccessRevokedEvent(targetMemberId)
        );
    }
}
