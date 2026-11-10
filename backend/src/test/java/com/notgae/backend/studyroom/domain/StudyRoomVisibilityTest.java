
package com.notgae.backend.studyroom.domain;

import com.notgae.backend.member.domain.Member;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomVisibilityTest {

    private final Member owner = mock(Member.class);

    @Test
    void defaultRoom_isPublic() {

        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name("공개 스터디룸")
                .capacity(10)
                .build();

        assertThat(room.getVisibility())
                .isEqualTo(StudyRoomVisibility.PUBLIC);

        assertThat(room.getPasswordHash()).isNull();
    }

    @Test
    void privateRoom_requiresPasswordHash() {

        assertThatThrownBy(() ->
                StudyRoom.builder()
                        .owner(owner)
                        .name("비공개 스터디룸")
                        .capacity(10)
                        .visibility(StudyRoomVisibility.PRIVATE)
                        .build()
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void privateRoom_acceptsEncodedPassword() {

        // Entity 구조 테스트용 가상 해시 값
        // 실제 비밀번호 해싱 검증은 다음 단계에서 진행
        String encodedPassword = "encoded-password-test";

        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name("비공개 스터디룸")
                .capacity(10)
                .visibility(StudyRoomVisibility.PRIVATE)
                .passwordHash(encodedPassword)
                .build();

        assertThat(room.getVisibility())
                .isEqualTo(StudyRoomVisibility.PRIVATE);

        assertThat(room.getPasswordHash())
                .isEqualTo(encodedPassword);
    }

    @Test
    void publicRoom_rejectsPasswordHash() {

        assertThatThrownBy(() ->
                StudyRoom.builder()
                        .owner(owner)
                        .name("공개 스터디룸")
                        .capacity(10)
                        .visibility(StudyRoomVisibility.PUBLIC)
                        .passwordHash("unnecessary-hash")
                        .build()
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void privateRoom_canBecomePublic() {

        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name("비공개 스터디룸")
                .capacity(10)
                .visibility(StudyRoomVisibility.PRIVATE)
                .passwordHash("encoded-password-test")
                .build();

        room.changeVisibility(
                StudyRoomVisibility.PUBLIC,
                null
        );

        assertThat(room.getVisibility())
                .isEqualTo(StudyRoomVisibility.PUBLIC);

        assertThat(room.getPasswordHash()).isNull();
    }
}
