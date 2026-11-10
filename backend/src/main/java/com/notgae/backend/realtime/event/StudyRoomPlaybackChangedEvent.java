package com.notgae.backend.realtime.event;

public record StudyRoomPlaybackChangedEvent(
        Long roomId,
        long revision
) {}