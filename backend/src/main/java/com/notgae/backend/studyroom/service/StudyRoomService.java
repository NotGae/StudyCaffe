package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;

import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistHistory;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistHistoryRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;

import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.dto.*;
import com.notgae.backend.studyroom.repository.StudyRoomBanRepository;
import com.notgae.backend.studyroom.repository.projection.RoomMemberCount;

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

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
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
    private final PasswordEncoder passwordEncoder;
    private final RoomJoinAttemptLimiter joinAttemptLimiter;
    private final StudyRoomBanRepository banRepository;
    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final StudyRoomPlaylistHistoryRepository historyRepository;
    private final Clock clock;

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
        StudyRoomVisibility visibility =
                request.visibility() == null
                        ? StudyRoomVisibility.PUBLIC
                        : request.visibility();

        String passwordHash = encodeRoomPassword(
                visibility,
                request.password()
        );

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
                .visibility(visibility)
                .passwordHash(passwordHash)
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
        return join(roomId, memberId, null);
    }

    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public StudyRoomResponse join(
            Long roomId,
            UUID memberId,
            String password
    ) {
        // 1. 회원 행 잠금
        Member member = getMemberForUpdate(memberId);

        // 2. 방 행 잠금
        StudyRoom room = getRoomForUpdate(roomId);
        validateActive(room);

        // 밴된 회원은 PUBLIC / PRIVATE 구분 없이 가입 불가
        if (banRepository.existsByRoom_IdAndMember_Id(
                roomId,
                memberId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "이 스터디룸에 입장할 수 없습니다."
            );
        }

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

        if (room.isPrivate()) {
            // 비밀번호 검증 전에 시도 횟수를 선점
            joinAttemptLimiter.acquire(memberId, roomId);
        }

        verifyJoinPassword(room, password);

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

        eventPublisher.publishEvent(
                new StudyRoomRosterChangedEvent(roomId)
        );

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

        eventPublisher.publishEvent(
                new StudyRoomRosterChangedEvent(roomId)
        );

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
        long beforeRevision = room.playbackRevision();

        var activeItems = playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc(roomId);
        room.close();
        if (!activeItems.isEmpty()) {
            var closedAt = clock.instant();
            historyRepository.saveAll(activeItems.stream()
                    .map(item -> StudyRoomPlaylistHistory.cancelledOnRoomClose(item, closedAt))
                    .toList());
            // Release the room's current-item FK before deleting the active rows.
            roomRepository.flush();
            playlistRepository.deleteAll(activeItems);
            eventPublisher.publishEvent(new StudyRoomPlaylistChangedEvent(roomId));
        }

        if (beforeRevision != room.playbackRevision()) {
            eventPublisher.publishEvent(
                    new StudyRoomPlaybackChangedEvent(
                            roomId,
                            room.playbackRevision()
                    )
            );
        }

        roomMemberRepository.delete(ownerMembership);

        // 방 폐쇄 완료 후 방장의 WebSocket 연결 종료
        eventPublisher.publishEvent(
                new StudyRoomAccessRevokedEvent(memberId)
        );
    }

    // ==========================
    // 스터디룸 공개정책변경
    // ==========================

    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public StudyRoomResponse changeVisibility(
            Long roomId,
            UUID memberId,
            StudyRoomVisibilityChangeRequest request
    ) {

        // 1. 방 행 잠금
        StudyRoom room = getRoomForUpdate(roomId);

        // 2. 방장 권한 및 ACTIVE 검증
        validateOwner(room, memberId);
        validateActive(room);

        StudyRoomVisibility target = request.visibility();

        // 3. 공개 범위 필수
        if (target == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "변경할 공개 범위가 필요합니다."
            );
        }

        // 4. 같은 공개 범위로 변경하는 요청 거부
        if (room.getVisibility() == target) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "이미 해당 공개 범위로 설정되어 있습니다."
            );
        }

        String passwordHash;

        if (target == StudyRoomVisibility.PUBLIC) {

            // 5-A. 공개방으로 변경
            if (request.password() != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "공개방 전환 시 비밀번호를 전달할 수 없습니다."
                );
            }

            passwordHash = null;

        } else if (target == StudyRoomVisibility.PRIVATE) {

            // 5-B. 비공개방으로 변경
            // 기존 생성 API와 동일한 비밀번호 정책
            passwordHash = encodeRoomPassword(
                    StudyRoomVisibility.PRIVATE,
                    request.password()
            );

        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "지원하지 않는 공개 범위입니다."
            );
        }

        // 6. 도메인 상태 변경
        room.changeVisibility(
                target,
                passwordHash
        );

        // 7. 기존 가입 회원 유지
        long memberCount =
                roomMemberRepository.countByRoomId(roomId);

        return StudyRoomResponse.from(room, memberCount);
    }

    // ==========================
    // 스터디룸 비밀번호 변경
    // ==========================

    @Transactional
    @CacheEvict(
            cacheNames = "studyRoomDetail",
            key = "#roomId"
    )
    public void changePassword(
            Long roomId,
            UUID memberId,
            StudyRoomPasswordChangeRequest request
    ) {

        // 1. 방 행 잠금
        StudyRoom room = getRoomForUpdate(roomId);

        // 2. 방장 권한 및 ACTIVE 검증
        validateOwner(room, memberId);
        validateActive(room);

        // 3. 비공개방만 변경 허용
        if (!room.isPrivate()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "공개 스터디룸에는 비밀번호를 설정할 수 없습니다."
            );
        }

        // 4. 기존 비밀번호 규칙 검증 및 BCrypt 해싱
        String newPasswordHash = encodeRoomPassword(
                StudyRoomVisibility.PRIVATE,
                request.newPassword()
        );

        // 5. 도메인 메서드를 통한 변경
        room.changePassword(newPasswordHash);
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

    private String encodeRoomPassword(
            StudyRoomVisibility visibility,
            String rawPassword
    ) {

        // PUBLIC: 비밀번호 자체가 필요 없음
        if (visibility == StudyRoomVisibility.PUBLIC) {

            if (rawPassword != null
                    && !rawPassword.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "공개방에는 비밀번호를 설정할 수 없습니다."
                );
            }

            return null;
        }

        // PRIVATE: 비밀번호 필수
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "비공개방에는 비밀번호가 필요합니다."
            );
        }

        // 최소 8개 유니코드 문자
        int codePoints = rawPassword.codePointCount(
                0,
                rawPassword.length()
        );

        if (codePoints < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "비밀번호는 8자 이상이어야 합니다."
            );
        }

        // BCrypt 입력 길이 제한:
        // UTF-8 인코딩 기준 최대 72바이트
        int bytes = rawPassword
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (bytes > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다."
            );
        }

        // 비밀번호는 원본 그대로 해싱한다.
        // trim()이나 strip()을 적용하지 않는다.
        return passwordEncoder.encode(rawPassword);
    }

    private void verifyJoinPassword(
            StudyRoom room,
            String password
    ) {

        // 1. 공개방: 비밀번호 검증 없이 가입
        if (room.isPublic()) {
            return;
        }

        // 2. 알 수 없는 공개 범위는 허용하지 않음
        if (!room.isPrivate()) {
            throw new IllegalStateException(
                    "유효하지 않은 스터디룸 공개 범위입니다."
            );
        }

        // 3. 누락 / 빈 비밀번호 거부
        if (password == null || password.isBlank()) {
            throw invalidRoomPassword();
        }

        // 4. BCrypt 입력 제한
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidRoomPassword();
        }

        // 5. 저장된 해시를 이용해 비교
        String storedHash = room.getPasswordHash();

        if (storedHash == null
                || !passwordEncoder.matches(password, storedHash)) {

            throw invalidRoomPassword();
        }
    }

    private ResponseStatusException invalidRoomPassword() {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "스터디룸 비밀번호가 올바르지 않습니다."
        );
    }
}