package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.dto.StudyRoomMembersResponse;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudyRoomMemberQueryService {

    private final StudyRoomRepository roomRepository;

    private final StudyRoomMemberRepository
            roomMemberRepository;

    public StudyRoomMembersResponse getMembers(
            Long roomId,
            UUID memberId
    ) {

        // 1. 스터디룸 존재 여부
        StudyRoom room = roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        // 2. 활성 스터디룸 확인
        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_ACTIVE
            );
        }

        // 3. 가입한 회원만 조회 허용
        if (!roomMemberRepository
                .existsByRoomIdAndMemberId(roomId, memberId)) {

            throw new BusinessException(
                    ErrorCode.ROOM_NOT_JOINED
            );
        }

        // 4. 회원 정보 조회
        List<StudyRoomMembersResponse.MemberItem> members =
                roomMemberRepository
                        .findAllWithMemberByRoomId(roomId)
                        .stream()
                        .map(roomMember -> {

                            Member member =
                                    roomMember.getMember();

                            return new StudyRoomMembersResponse.MemberItem(
                                    member.getId(),
                                    member.getName(),
                                    member.getProfileImage(),
                                    member.isGuest()
                            );
                        })
                        .toList();

        return new StudyRoomMembersResponse(
                roomId,
                members
        );
    }
}