package com.notgae.backend.studyroom.domain;

import java.time.Instant;

public record StudyRoomPlaybackSnapshot(
        Long roomId,
        StudyRoomPlaybackStatus status,
        String videoId,
        long basePositionMs,
        Instant anchorAt,
        long currentPositionMs,
        long revision,
        Instant serverTime
) {}