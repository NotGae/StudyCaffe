package com.notgae.backend.studyroom.domain;

import com.notgae.backend.member.domain.Member;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomWatchPolicyTest {

    private final Member owner = mock(Member.class);

    private StudyRoom createRoom() {
        return StudyRoom.builder()
                .owner(owner)
                .name("같이보기 테스트")
                .description("재생목록 테스트")
                .capacity(5)
                .build();
    }

    @Test
    void newRoom_watchDisabledByDefault() {
        StudyRoom room = createRoom();

        assertThat(room.isWatchEnabled()).isFalse();
    }

    @Test
    void watchSetting_canBeEnabledAndDisabled() {
        StudyRoom room = createRoom();

        room.changeWatchEnabled(true);
        assertThat(room.isWatchEnabled()).isTrue();

        room.changeWatchEnabled(false);
        assertThat(room.isWatchEnabled()).isFalse();
    }

    @Test
    void closedRoom_cannotChangeWatchSetting() {
        StudyRoom room = createRoom();
        room.close();

        assertThatThrownBy(
                () -> room.changeWatchEnabled(true)
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void disabledRoom_evenOwnerCannotAddVideo() {
        StudyRoom room = createRoom();

        assertThatThrownBy(
                () -> StudyRoomPlaylistItem.of(
                        room,
                        owner,
                        "dQw4w9WgXcQ",
                        0L
                )
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void enabledRoom_canCreatePlaylistItem() {
        StudyRoom room = createRoom();
        room.changeWatchEnabled(true);

        StudyRoomPlaylistItem item =
                StudyRoomPlaylistItem.of(
                        room,
                        owner,
                        "dQw4w9WgXcQ",
                        0L
                );

        assertThat(item.getRoom()).isSameAs(room);
        assertThat(item.getAddedBy()).isSameAs(owner);
        assertThat(item.getVideoId())
                .isEqualTo("dQw4w9WgXcQ");
        assertThat(item.getSortOrder()).isZero();
    }

    @Test
    void invalidVideoId_isRejected() {
        StudyRoom room = createRoom();
        room.changeWatchEnabled(true);

        assertThatThrownBy(
                () -> StudyRoomPlaylistItem.of(
                        room,
                        owner,
                        "invalid",
                        0L
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void negativeSortOrder_isRejected() {
        StudyRoom room = createRoom();
        room.changeWatchEnabled(true);

        assertThatThrownBy(
                () -> StudyRoomPlaylistItem.of(
                        room,
                        owner,
                        "dQw4w9WgXcQ",
                        -1L
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }
}