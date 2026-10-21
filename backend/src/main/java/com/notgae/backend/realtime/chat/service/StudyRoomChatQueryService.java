package com.notgae.backend.realtime.chat.service;

import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatHistoryResponse;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatMessageResponse;
import com.notgae.backend.realtime.chat.repository.StudyRoomChatMessageRepository;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudyRoomChatQueryService {

    private static final int MAX_SIZE = 50;

    private final StudyRoomChatMessageRepository chatRepository;
    private final StudyRoomAuthorizationService authorizationService;

    public StudyRoomChatHistoryResponse getHistory(
            Long roomId,
            UUID memberId,
            Long cursor,
            int size
    ) {

        // 1. 페이징 파라미터 검증
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException(
                    "조회 개수는 1~50이어야 합니다."
            );
        }

        if (cursor != null && cursor <= 0) {
            throw new IllegalArgumentException(
                    "커서는 양수여야 합니다."
            );
        }

        // 2. 현재 회원의 방 소속 및 활성 상태 확인
        authorizationService.verifyMembership(
                memberId,
                roomId
        );

        // 3. hasNext 확인을 위해 한 개 더 조회
        Pageable pageable = PageRequest.of(
                0,
                size + 1
        );

        List<StudyRoomChatMessage> fetched;

        if (cursor == null) {
            fetched = chatRepository.findLatestByRoomId(
                    roomId,
                    pageable
            );
        } else {
            fetched = chatRepository.findBeforeCursor(
                    roomId,
                    cursor,
                    pageable
            );
        }

        // 4. 추가 페이지 존재 여부
        boolean hasNext = fetched.size() > size;

        // 5. 실제 응답할 메시지 개수 제한
        int resultSize = Math.min(
                size,
                fetched.size()
        );

        List<StudyRoomChatMessage> selected =
                new ArrayList<>(
                        fetched.subList(0, resultSize)
                );

        // 현재는 ID 내림차순
        // 가장 마지막 항목이 가장 오래된 메시지
        Long nextCursor = null;

        if (hasNext) {
            nextCursor = selected
                    .get(selected.size() - 1)
                    .getId();
        }

        // 6. 프론트엔드 출력 순서로 변환
        // 오래된 메시지 -> 최신 메시지
        Collections.reverse(selected);

        List<StudyRoomChatMessageResponse> messages =
                selected.stream()
                        .map(StudyRoomChatMessageResponse::from)
                        .toList();

        return new StudyRoomChatHistoryResponse(
                messages,
                nextCursor,
                hasNext
        );
    }
}
