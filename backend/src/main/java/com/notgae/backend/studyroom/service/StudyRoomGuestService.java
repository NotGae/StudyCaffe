package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.dto.StudyRoomResponse;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class StudyRoomGuestService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final GuestJoinAttemptLimiter guestJoinAttemptLimiter;
    private final ApplicationEventPublisher eventPublisher;
    private final CacheManager cacheManager;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public record GuestJoinResult(StudyRoomResponse room, Member guest) {
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @CacheEvict(cacheNames = "studyRoomDetail", key = "#roomId")
    public GuestJoinResult joinAsGuest(
            Long roomId,
            String rawNickname,
            String password,
            String clientIp
    ) {
        String normalizedNickname = rawNickname == null ? "" : rawNickname.trim();
        if (normalizedNickname.isEmpty() || normalizedNickname.length() > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "게스트 닉네임은 공백을 제외하고 1~20자로 입력해 주세요."
            );
        }

        // 1. DB 잠금 밖에서 IP 기준 게스트 입장 시도 제한
        guestJoinAttemptLimiter.acquire(clientIp);

        // 2. 비잠금 사전 검증
        GuestJoinPreflight preflight = executeInReadOnlyTx(() -> {
            StudyRoom room = roomRepository.findById(roomId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
            validateActive(room);
            validateGuestsAllowed(room);
            return new GuestJoinPreflight(room.isPrivate(), room.getPasswordHash());
        });

        // 3. DB 잠금 밖에서 BCrypt 비밀번호 검증
        if (preflight.isPrivate()) {
            verifyPasswordHash(preflight.passwordHash(), password);
        }

        // 4. 짧은 쓰기 트랜잭션: 방 행 락 + 최신 상태 재검증 + 임시 게스트 생성 및 입장
        return executeInTx(() -> {
            StudyRoom room = roomRepository.findByIdForUpdate(roomId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
            validateActive(room);
            validateGuestsAllowed(room);

            if (room.isPrivate() && (!preflight.isPrivate()
                    || !Objects.equals(preflight.passwordHash(), room.getPasswordHash()))) {
                verifyPasswordHash(room.getPasswordHash(), password);
            }

            long memberCount = roomMemberRepository.countByRoomId(roomId);
            if (memberCount >= room.getCapacity()) {
                throw new BusinessException(ErrorCode.ROOM_FULL);
            }

            Member guest = memberRepository.save(Member.createGuest(normalizedNickname));

            StudyRoomMember membership = StudyRoomMember.builder()
                    .room(room)
                    .member(guest)
                    .build();
            roomMemberRepository.save(membership);

            eventPublisher.publishEvent(new StudyRoomRosterChangedEvent(roomId));

            return new GuestJoinResult(StudyRoomResponse.from(room, memberCount + 1), guest);
        });
    }

    @Transactional
    public void cleanupGuestOnLogout(UUID memberId) {
        Member member = memberRepository.findByIdForUpdate(memberId).orElse(null);
        if (member == null || !member.isGuest() || member.isDeleted()) {
            return;
        }

        roomMemberRepository.findByMemberId(memberId).ifPresent(membership -> {
            Long roomId = membership.getRoom().getId();
            roomRepository.findByIdForUpdate(roomId);
            roomMemberRepository.delete(membership);
            evictRoomCache(roomId);
            eventPublisher.publishEvent(new StudyRoomRosterChangedEvent(roomId));
        });

        member.withdraw(clock.instant());
        eventPublisher.publishEvent(new StudyRoomAccessRevokedEvent(memberId));
    }

    private void evictRoomCache(Long roomId) {
        if (cacheManager == null) {
            return;
        }
        Cache cache = cacheManager.getCache("studyRoomDetail");
        if (cache != null) {
            cache.evict(roomId);
        }
    }

    private void validateActive(StudyRoom room) {
        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }
    }

    private void validateGuestsAllowed(StudyRoom room) {
        if (!room.isAllowGuests()) {
            throw new BusinessException(ErrorCode.ROOM_GUEST_NOT_ALLOWED);
        }
    }

    private void verifyPasswordHash(String storedHash, String password) {
        if (password == null
                || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || storedHash == null
                || !passwordEncoder.matches(password, storedHash)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "비밀번호가 올바르지 않습니다.");
        }
    }

    private <T> T executeInTx(Supplier<T> action) {
        if (transactionTemplate == null) {
            return action.get();
        }
        return transactionTemplate.execute(status -> action.get());
    }

    private <T> T executeInReadOnlyTx(Supplier<T> action) {
        if (transactionTemplate == null) {
            return action.get();
        }
        TransactionTemplate readOnlyTemplate = new TransactionTemplate(
                Objects.requireNonNull(transactionTemplate.getTransactionManager())
        );
        readOnlyTemplate.setReadOnly(true);
        return readOnlyTemplate.execute(status -> action.get());
    }

    private record GuestJoinPreflight(boolean isPrivate, String passwordHash) {
    }
}
