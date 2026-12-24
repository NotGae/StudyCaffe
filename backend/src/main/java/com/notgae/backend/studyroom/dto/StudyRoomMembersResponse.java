package com.notgae.backend.studyroom.dto;

import java.util.List;
import java.util.UUID;

public record StudyRoomMembersResponse(
        Long roomId,
        List<MemberItem> members
) {

    public record MemberItem(
            UUID memberId,
            String name,
            String profileImage,
            boolean guest
    ) {
        public MemberItem(UUID memberId, String name, String profileImage) {
            this(memberId, name, profileImage, false);
        }
    }
}