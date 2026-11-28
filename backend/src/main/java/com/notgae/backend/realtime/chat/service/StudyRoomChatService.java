package com.notgae.backend.realtime.chat.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatHistoryResponse;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatMessageResponse;
import com.notgae.backend.realtime.chat.event.StudyRoomChatSentEvent;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyRoomChatService {

    private static final int MAX_HISTORY_SIZE = 50;

    private final MemberRepository memberRepository;
    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomChatMessageRepository chatRepository;
    private final StudyRoomAuthorizationService authorizationService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional
    public void send(
            Long roomId,
            UUID memberId,
            String content
    ) {

        // 1. 입력값 검증
        String normalized =
                content == null ? "" : content.strip();

        if (normalized.isEmpty()
                || normalized.length() > 500) {
            throw new IllegalArgumentException(
                    "채팅 메시지는 1~500자여야 합니다."
            );
        }

        // 2. 회원 락 획득
        Member member = memberRepository
                .findByIdForUpdate(memberId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.MEMBER_NOT_FOUND
                        )
                );

        // 3. 스터디룸 공유 락(PostgreSQL FOR SHARE) 획득
        // 동시 채팅끼리는 병렬 실행하되, 방 폐쇄/변경(FOR UPDATE)과는 엄격히 직렬화한다.
        StudyRoom room = roomRepository
                .findByIdForShare(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        // 4. 활성 스터디룸인지 검증
        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_ACTIVE
            );
        }

        // 5. 실제 소속 회원인지 재검증
        if (!roomMemberRepository.existsByRoomIdAndMemberId(
                roomId,
                memberId
        )) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_JOINED
            );
        }

        // 6. 메시지 엔티티 생성
        StudyRoomChatMessage message =
                StudyRoomChatMessage.create(
                        room,
                        member,
                        normalized,
                        clock.instant()
                );

        // 7. PostgreSQL 저장
        StudyRoomChatMessage saved =
                chatRepository.saveAndFlush(message);

        // 8. 브로드캐스트용 응답 생성
        StudyRoomChatMessageResponse response =
                StudyRoomChatMessageResponse.from(saved);

        // 9. 트랜잭션 커밋 후 브로드캐스트
        eventPublisher.publishEvent(
                new StudyRoomChatSentEvent(
                        roomId,
                        response
                )
        );
    }

    @Transactional(readOnly = true)
    public StudyRoomChatHistoryResponse getHistory(
            Long roomId,
            UUID memberId,
            Long cursor,
            int size
    ) {
        if (size < 1 || size > MAX_HISTORY_SIZE) {
            throw new IllegalArgumentException("조회 개수는 1~50이어야 합니다.");
        }
        if (cursor != null && cursor <= 0) {
            throw new IllegalArgumentException("커서는 양수여야 합니다.");
        }

        authorizationService.verifyMembership(memberId, roomId);

        Pageable pageable = PageRequest.of(0, size + 1);
        List<StudyRoomChatMessage> fetched = (cursor == null)
                ? chatRepository.findLatestByRoomId(roomId, pageable)
                : chatRepository.findBeforeCursor(roomId, cursor, pageable);

        boolean hasNext = fetched.size() > size;
        int resultSize = Math.min(size, fetched.size());
        List<StudyRoomChatMessage> selected = new ArrayList<>(fetched.subList(0, resultSize));

        Long nextCursor = hasNext ? selected.get(selected.size() - 1).getId() : null;
        Collections.reverse(selected);

        List<StudyRoomChatMessageResponse> messages = selected.stream()
                .map(StudyRoomChatMessageResponse::from)
                .toList();

        return new StudyRoomChatHistoryResponse(messages, nextCursor, hasNext);
    }
}
