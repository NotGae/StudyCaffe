package com.notgae.backend.realtime.event;

public record StudyRoomWatchSettingsChangedEvent(
        Long roomId,
        boolean watchEnabled
) {}