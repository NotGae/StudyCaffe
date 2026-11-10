package com.notgae.backend.studyroom.service;

import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyRoomOwnerOfflineTxService {

    private final StudyRoomRepository roomRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional
    public boolean pauseForOwnerOffline(
            Long roomId,
            UUID ownerId
    ) {
        Objects.requireNonNull(roomId, "roomId");
        Objects.requireNonNull(ownerId, "ownerId");

        // 기존 방 단위 비관적 락
        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElse(null);

        if (room == null
                || room.getStatus() != StudyRoomStatus.ACTIVE
                || !room.isOwner(ownerId)) {

            return false;
        }

        long previousRevision = room.playbackRevision();
        long previousAutoRevision = room.getAutoPlaybackRevision();

        boolean changed = room.pauseForOwnerOffline(
                Instant.now(clock)
        );

        if (!changed) {
            return false;
        }

        if (room.getAutoPlaybackRevision() != previousAutoRevision) {
            eventPublisher.publishEvent(
                    new StudyRoomAutoPlaybackSettingsChangedEvent(roomId)
            );
        }

        if (room.playbackRevision() != previousRevision) {
            eventPublisher.publishEvent(
                    new StudyRoomPlaybackChangedEvent(
                            roomId,
                            room.playbackRevision()
                    )
            );
        }

        return true;
    }
}