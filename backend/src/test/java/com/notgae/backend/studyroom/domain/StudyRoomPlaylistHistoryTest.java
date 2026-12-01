package com.notgae.backend.studyroom.domain;

import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaylistHistory;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.watch.domain.StudyRoomQueueFinalStatus;
import com.notgae.backend.studyroom.watch.domain.StudyRoomQueueStatus;

import com.notgae.backend.member.domain.Member;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyRoomPlaylistHistoryTest {

    private static final Instant REQUESTED_AT =
            Instant.parse("2026-11-03T01:00:00Z");

    private static final Instant STARTED_AT =
            Instant.parse("2026-11-03T01:00:10Z");

    private static final Instant FINISHED_AT =
            Instant.parse("2026-11-03T01:01:10Z");

    private StudyRoomPlaylistItem createPlayingItem() {

        StudyRoomPlaylistItem item =
                mock(StudyRoomPlaylistItem.class);

        StudyRoom room = mock(StudyRoom.class);
        Member member = mock(Member.class);

        when(item.getId()).thenReturn(100L);
        when(item.getRoom()).thenReturn(room);
        when(item.getAddedBy()).thenReturn(member);

        when(item.getVideoId())
                .thenReturn("dQw4w9WgXcQ");

        when(item.getVideoTitle())
                .thenReturn("테스트 영상");

        when(item.getChannelTitle())
                .thenReturn("테스트 채널");

        when(item.getDurationMs())
                .thenReturn(120_000L);

        when(item.getQueueStatus())
                .thenReturn(StudyRoomQueueStatus.PLAYING);

        when(item.getCreatedAt())
                .thenReturn(REQUESTED_AT);

        when(item.getStartedAt())
                .thenReturn(STARTED_AT);

        return item;
    }

    @Test
    void completed_createsHistory() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        // when
        StudyRoomPlaylistHistory history =
                StudyRoomPlaylistHistory.completed(
                        item,
                        FINISHED_AT
                );

        // then
        assertThat(history.getOriginalItemId())
                .isEqualTo(100L);

        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.COMPLETED);

        assertThat(history.getVideoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(history.getVideoTitle())
                .isEqualTo("테스트 영상");

        assertThat(history.getDurationMs())
                .isEqualTo(120_000L);

        assertThat(history.getRequestedAt())
                .isEqualTo(REQUESTED_AT);

        assertThat(history.getStartedAt())
                .isEqualTo(STARTED_AT);

        assertThat(history.getFinishedAt())
                .isEqualTo(FINISHED_AT);

        assertThat(history.getFailureReason())
                .isNull();
    }

    @Test
    void skipped_createsHistory() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        // when
        StudyRoomPlaylistHistory history =
                StudyRoomPlaylistHistory.skipped(
                        item,
                        FINISHED_AT
                );

        // then
        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);

        assertThat(history.getOriginalItemId())
                .isEqualTo(100L);

        assertThat(history.getFailureReason())
                .isNull();
    }

    @Test
    void failed_createsHistoryWithReason() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        // when
        StudyRoomPlaylistHistory history =
                StudyRoomPlaylistHistory.failed(
                        item,
                        FINISHED_AT,
                        "YOUTUBE_VIDEO_UNAVAILABLE"
                );

        // then
        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.FAILED);

        assertThat(history.getFailureReason())
                .isEqualTo("YOUTUBE_VIDEO_UNAVAILABLE");
    }

    @Test
    void failed_queuedItem_isAllowed() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        when(item.getQueueStatus())
                .thenReturn(StudyRoomQueueStatus.QUEUED);

        when(item.getStartedAt()).thenReturn(null);

        // when
        StudyRoomPlaylistHistory history =
                StudyRoomPlaylistHistory.failed(
                        item,
                        FINISHED_AT,
                        "VIDEO_NOT_EMBEDDABLE"
                );

        // then
        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.FAILED);

        assertThat(history.getStartedAt()).isNull();
    }

    @Test
    void completed_queuedItem_throwsException() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        when(item.getQueueStatus())
                .thenReturn(StudyRoomQueueStatus.QUEUED);

        // when & then
        assertThatThrownBy(() ->
                StudyRoomPlaylistHistory.completed(
                        item,
                        FINISHED_AT
                )
        )
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failed_withoutReason_throwsException() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        // when & then
        assertThatThrownBy(() ->
                StudyRoomPlaylistHistory.failed(
                        item,
                        FINISHED_AT,
                        null
                )
        )
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void completed_beforeStartedAt_throwsException() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        Instant invalidFinishedAt =
                STARTED_AT.minusSeconds(1);

        // when & then
        assertThatThrownBy(() ->
                StudyRoomPlaylistHistory.completed(
                        item,
                        invalidFinishedAt
                )
        )
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void completed_unsavedItem_throwsException() {

        // given
        StudyRoomPlaylistItem item = createPlayingItem();

        when(item.getId()).thenReturn(null);

        // when & then
        assertThatThrownBy(() ->
                StudyRoomPlaylistHistory.completed(
                        item,
                        FINISHED_AT
                )
        )
                .isInstanceOf(IllegalArgumentException.class);
    }
}