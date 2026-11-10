package com.notgae.backend.studyroom.dto;

import com.notgae.backend.studyroom.domain.*;

import java.time.Instant;

public record StudyRoomAutoPlaybackResponse(
        Long roomId,
        boolean autoPlaybackEnabled,
        StudyRoomPlaybackStopReason stopReason,
        StudyRoomPlaybackStatus status,
        Long playbackItemId,
        String videoId,
        long currentPositionMs,
        long revision,
        long autoPlaybackRevision,
        Instant serverTime
) {
    public static StudyRoomAutoPlaybackResponse from(
            StudyRoom room,
            Instant now
    ) {
        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        return new StudyRoomAutoPlaybackResponse(
                room.getId(),
                room.isAutoPlaybackEnabled(),
                room.getPlaybackStopReason(),
                snapshot.status(),
                room.getPlaybackItem() == null
                        ? null
                        : room.getPlaybackItem().getId(),
                snapshot.videoId(),
                snapshot.currentPositionMs(),
                snapshot.revision(),
                room.getAutoPlaybackRevision(),
                now
        );
    }
}