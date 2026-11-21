package com.notgae.backend.realtime.event;

import java.time.Instant;
import java.util.UUID;

public record StudyRoomOwnerLookupFailedEvent(
        UUID ownerId,
        long generation,
        Instant disconnectedAt
) {}