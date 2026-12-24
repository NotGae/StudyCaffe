package com.notgae.backend.studyroom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudyRoomUpdateRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @Size(max = 500)
        String description,

        @Size(max = 30)
        String category,

        @Size(max = 200)
        String notice,

        Boolean allowGuests
) {
        public StudyRoomUpdateRequest(String name, String description) {
                this(name, description, null, null, null);
        }

        public StudyRoomUpdateRequest(String name, String description, String category, String notice) {
                this(name, description, category, notice, null);
        }
}