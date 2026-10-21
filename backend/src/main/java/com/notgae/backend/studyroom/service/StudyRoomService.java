package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;

import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;

import com.notgae.backend.studyroom.dto.MyStudyRoomResponse;
import com.notgae.backend.studyroom.repository.projection.RoomMemberCount;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomUpdateRequest;
import com.notgae.backend.studyroom.dto.StudyRoomResponse;

import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;

import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudyRoomService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final MemberRepository memberRepository;
    private final StudySessionRepository sessionRepository;
    private final ApplicationEventPublisher eventPublisher;

    private static final List<StudySessionStatus> ACTIVE_STATUSES =
            List.of(
                    StudySessionStatus.STUDYING,
                    StudySessionStatus.PAUSED
            );


    // ==========================
    // 내가 소속된 스터디룸 조회
    // ==========================

    public MyStudyRoomResponse getMyRoom(UUID memberId) {

        Long roomId = roomMemberRepository
                .findByMemberId(memberId)
                .map(membership -> membership.getRoom().getId())
                .orElse(null);

        return new MyStudyRoomResponse(roomId);
    }

    // ==========================
    // 스터디룸 생성
    // ==========================


    @Transactional
    public StudyRoomResponse create(
            UUID memberId,
            StudyRoomCreateRequest request
    ) {
        // 1. 회원 행 잠금
        Member member = getMemberForUpdate(memberId);

        // 2. 이미 방에 소속되어 있는지 확인
        if (roomMemberRepository.findByMemberId(memberId).isPresent()) {
            throw new BusinessException(
                    ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM
            );
        }

        // 3. 방 생성
        int capacity = request.capacity() == null
                ? 10
                : request.capacity();

        StudyRoom room = StudyRoom.builder()
                .owner(member)
                .name(request.name())
                .description(request.description())
                .capacity(capacity)
                .build();

        roomRepository.save(room);

        // 4. 방장 자동 가입
        StudyRoomMember roomMember = StudyRoomMember.builder()
                .room(room)
                .member(member)
                .build();

        roomMemberRepository.save(roomMember);

        return StudyRoomResponse.from(room, 1);
    }


    // ==========================
    // 공개 스터디룸 목록
    // ==========================

    public Page<StudyRoomResponse> findAll(Pageable pageable) {

        Page<StudyRoom> rooms =
                roomRepository.findByStatus(
                        StudyRoomStatus.ACTIVE,
                        pageable
                );

        if (rooms.isEmpty()) {
            return rooms.map(room ->
                    StudyRoomResponse.from(room, 0)
            );
        }

        List<Long> roomIds = rooms.getContent().stream()
                .map(StudyRoom::getId)
                .toList();

        Map<Long, Long> memberCounts =
                roomMemberRepository.countMembersByRoomIds(roomIds)
                        .stream()
                        .collect(Collectors.toMap(
                                RoomMemberCount::getRoomId,
                                RoomMemberCount::getMemberCount
                        ));

        return rooms.map(room ->
                StudyRoomResponse.from(
                        room,
                        memberCounts.getOrDefault(room.getId(), 0L)
                )
        );
    }

    // ==========================
    // 스터디룸 상세
    // ==========================

    @Cacheable(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public StudyRoomResponse findById(Long roomId) {

        StudyRoom room = getRoom(roomId);

        long count = roomMemberRepository.countByRoomId(roomId);

        return StudyRoomResponse.from(room, count);
    }

    // ==========================
    // 스터디룸 가입
    // ==========================


    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public StudyRoomResponse join(
            Long roomId,
            UUID memberId
    ) {
        // 1. 회원 행 잠금
        Member member = getMemberForUpdate(memberId);

        // 2. 방 행 잠금
        StudyRoom room = getRoomForUpdate(roomId);
        validateActive(room);

        // 3. 현재 소속 방 확인
        var membership = roomMemberRepository.findByMemberId(memberId);

        if (membership.isPresent()) {
            Long currentRoomId = membership.get().getRoom().getId();

            if (currentRoomId.equals(roomId)) {
                throw new BusinessException(
                        ErrorCode.ROOM_ALREADY_JOINED
                );
            }

            throw new BusinessException(
                    ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM
            );
        }

        // 4. 정원 검사
        long memberCount =
                roomMemberRepository.countByRoomId(roomId);

        if (memberCount >= room.getCapacity()) {
            throw new BusinessException(ErrorCode.ROOM_FULL);
        }

        // 5. 가입
        StudyRoomMember roomMember = StudyRoomMember.builder()
                .room(room)
                .member(member)
                .build();

        roomMemberRepository.save(roomMember);

        return StudyRoomResponse.from(room, memberCount + 1);
    }


    // ==========================
    // 스터디룸 탈퇴
    // ==========================


    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public void leave(Long roomId, UUID memberId) {

        // 1. 회원 행 잠금
        getMemberForUpdate(memberId);

        // 2. 방 행 잠금
        StudyRoom room = getRoomForUpdate(roomId);

        // 3. 방장은 탈퇴 불가
        if (room.getOwner().getId().equals(memberId)) {
            throw new BusinessException(
                    ErrorCode.ROOM_OWNER_CANNOT_LEAVE
            );
        }

        // 4. 가입 여부 검증
        StudyRoomMember roomMember = roomMemberRepository
                .findByRoomIdAndMemberId(roomId, memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_JOINED)
                );

        // 5. 공부 중이거나 일시정지 중이면 탈퇴 불가
        boolean hasActiveSession =
                sessionRepository.existsByMemberIdAndStatusIn(
                        memberId,
                        ACTIVE_STATUSES
                );

        if (hasActiveSession) {
            throw new BusinessException(
                    ErrorCode.ACTIVE_SESSION_EXISTS
            );
        }

        // 6. 소속 관계 제거
        roomMemberRepository.delete(roomMember);

        // 트랜잭션 커밋 후 해당 회원의 WebSocket 연결 종료
        eventPublisher.publishEvent(
                new StudyRoomAccessRevokedEvent(memberId)
        );
    }


    // ==========================
    // 스터디룸 수정
    // ==========================

    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public StudyRoomResponse update(
            Long roomId,
            UUID memberId,
            StudyRoomUpdateRequest request
    ) {
        StudyRoom room = getRoomForUpdate(roomId);

        validateOwner(room, memberId);
        validateActive(room);

        room.update(
                request.name(),
                request.description()
        );

        long count = roomMemberRepository.countByRoomId(roomId);

        return StudyRoomResponse.from(room, count);
    }

    // ==========================
    // 스터디룸 폐쇄
    // ==========================


    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public void close(Long roomId, UUID memberId) {

        // 1. 회원 행 잠금
        getMemberForUpdate(memberId);

        // 2. 방 행 잠금
        StudyRoom room = getRoomForUpdate(roomId);

        validateOwner(room, memberId);
        validateActive(room);

        // 3. 방장만 남아 있어야 폐쇄 가능
        long memberCount =
                roomMemberRepository.countByRoomId(roomId);

        if (memberCount > 1) {
            throw new BusinessException(
                    ErrorCode.ROOM_HAS_MEMBERS
            );
        }

        // 4. 공부 중이면 폐쇄 불가
        if (sessionRepository.existsByMemberIdAndStatusIn(
                memberId,
                ACTIVE_STATUSES
        )) {
            throw new BusinessException(
                    ErrorCode.ACTIVE_SESSION_EXISTS
            );
        }

        // 5. 방장 소속 정보 조회
        StudyRoomMember ownerMembership = roomMemberRepository
                .findByRoomIdAndMemberId(roomId, memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_JOINED)
                );

        // 6. 방 폐쇄 + 소속 해제
        room.close();
        roomMemberRepository.delete(ownerMembership);

        // 방 폐쇄 완료 후 방장의 WebSocket 연결 종료
        eventPublisher.publishEvent(
                new StudyRoomAccessRevokedEvent(memberId)
        );
    }


    // ==========================
    // Private Helpers
    // ==========================

    private Member getMemberForUpdate(UUID memberId) {
        return memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND)
                );
    }

    private StudyRoom getRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );
    }

    private StudyRoom getRoomForUpdate(Long roomId) {
        return roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );
    }

    private void validateActive(StudyRoom room) {
        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }
    }

    private void validateOwner(
            StudyRoom room,
            UUID memberId
    ) {
        if (!room.getOwner().getId().equals(memberId)) {
            throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY);
        }
    }
}