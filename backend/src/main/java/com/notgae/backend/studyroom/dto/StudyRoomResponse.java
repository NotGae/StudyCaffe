package com.notgae.backend.studyroom.dto;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;

import java.time.Instant;
import java.util.UUID;

public record StudyRoomResponse(
        Long id,
        UUID ownerId,
        String name,
        String description,
        Integer capacity,
        long memberCount,
        StudyRoomStatus status,
        Instant createdAt,
        StudyRoomVisibility visibility,
        boolean passwordRequired,
        String category,
        String notice,
        boolean allowGuests
) {

    public StudyRoomResponse(
            Long id,
            UUID ownerId,
            String name,
            String description,
            Integer capacity,
            long memberCount,
            StudyRoomStatus status,
            Instant createdAt,
            StudyRoomVisibility visibility,
            boolean passwordRequired
    ) {
        this(id, ownerId, name, description, capacity, memberCount, status, createdAt, visibility, passwordRequired, null, null, false);
    }

    public StudyRoomResponse(
            Long id,
            UUID ownerId,
            String name,
            String description,
            Integer capacity,
            long memberCount,
            StudyRoomStatus status,
            Instant createdAt,
            StudyRoomVisibility visibility,
            boolean passwordRequired,
            String category,
            String notice
    ) {
        this(id, ownerId, name, description, capacity, memberCount, status, createdAt, visibility, passwordRequired, category, notice, false);
    }

    public static StudyRoomResponse from(
            StudyRoom room,
            long memberCount
    ) {
        return new StudyRoomResponse(
                room.getId(),
                room.getOwner().getId(),
                room.getName(),
                room.getDescription(),
                room.getCapacity(),
                memberCount,
                room.getStatus(),
                room.getCreatedAt(),
                room.getVisibility(),
                room.isPrivate(),
                room.getCategory(),
                room.getNotice(),
                room.isAllowGuests()
        );
    }
}