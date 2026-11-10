package com.notgae.backend.studyroom.dto;

import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class StudyRoomPlaylistDtos {

    private StudyRoomPlaylistDtos() {}

    public record AddRequest(
            @NotBlank String url
    ) {}

    public record ReorderRequest(
            @NotNull List<@NotNull Long> itemIds
    ) {}

    public record WatchSettingsRequest(
            @NotNull Boolean enabled
    ) {}

    public record ItemResponse(
            Long id,
            String videoId,
            long sortOrder,
            UUID addedBy,
            Instant createdAt
    ) {
        public static ItemResponse from(
                StudyRoomPlaylistItem item
        ) {
            return new ItemResponse(
                    item.getId(),
                    item.getVideoId(),
                    item.getSortOrder(),
                    item.getAddedBy().getId(),
                    item.getCreatedAt()
            );
        }
    }

    public record PlaylistResponse(
            Long roomId,
            boolean watchEnabled,
            List<ItemResponse> items
    ) {}

    public record WatchSettingsResponse(
            Long roomId,
            boolean watchEnabled
    ) {}
}