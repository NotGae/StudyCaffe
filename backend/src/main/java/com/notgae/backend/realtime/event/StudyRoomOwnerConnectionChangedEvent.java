package com.notgae.backend.realtime.event;

import java.util.UUID;

public record StudyRoomOwnerConnectionChangedEvent(
        Long roomId,
        UUID ownerId,
        boolean online,
        long generation
) {}