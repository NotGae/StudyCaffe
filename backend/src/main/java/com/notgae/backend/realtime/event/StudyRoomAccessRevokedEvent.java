package com.notgae.backend.realtime.event;

import java.util.UUID;

public record StudyRoomAccessRevokedEvent(
        UUID memberId
) {
}
