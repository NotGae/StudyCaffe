package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * 유튜브 재생목록 단위 테스트에서 사용하는 공통 Fixture.
 *
 * 영속화, Mockito Stub, 자동재생 활성화 및 재생 상태 변경은
 * 담당하지 않는다. 각 테스트에서 명시적으로 설정한다.
 */
final class StudyRoomPlaylistTestFixture {

    private StudyRoomPlaylistTestFixture() {
    }

    static StudyRoom newRoom(
            long roomId,
            Member owner,
            String name,
            String description
    ) {
        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name(name)
                .description(description)
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(
                room,
                "id",
                roomId
        );

        return room;
    }

    static StudyRoomPlaylistItem newItem(
            StudyRoom room,
            Member requester,
            long itemId,
            String videoId,
            long sortOrder
    ) {
        StudyRoomPlaylistItem item =
                StudyRoomPlaylistItem.of(
                        room,
                        requester,
                        videoId,
                        sortOrder
                );

        ReflectionTestUtils.setField(
                item,
                "id",
                itemId
        );

        return item;
    }
}
