package com.notgae.backend.realtime.security;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyRoomAuthorizationService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository memberRepository;

    @Transactional(readOnly = true)
    public void verifyMembership(UUID memberId, Long roomId) {

        StudyRoom room = roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Access to study room denied"
                        )
                );

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new AccessDeniedException(
                    "Access to study room denied"
            );
        }

        boolean joined =
                memberRepository.existsByRoomIdAndMemberId(
                        roomId,
                        memberId
                );

        if (!joined) {
            throw new AccessDeniedException(
                    "Access to study room denied"
            );
        }
    }
}
