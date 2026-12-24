package com.notgae.backend.studyroom.dto;

import com.notgae.backend.studyroom.domain.StudyRoomVisibility;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudyRoomCreateRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @Size(max = 500)
        String description,

        @Min(2)
        @Max(50)
        Integer capacity,

        StudyRoomVisibility visibility,

        String password,

        @Size(max = 30)
        String category,

        @Size(max = 200)
        String notice,

        Boolean allowGuests
) {
        public StudyRoomCreateRequest(
                String name,
                String description,
                Integer capacity
        ) {
                this(name, description, capacity, null, null, null, null, null);
        }

        public StudyRoomCreateRequest(
                String name,
                String description,
                Integer capacity,
                StudyRoomVisibility visibility,
                String password
        ) {
                this(name, description, capacity, visibility, password, null, null, null);
        }

        public StudyRoomCreateRequest(
                String name,
                String description,
                Integer capacity,
                StudyRoomVisibility visibility,
                String password,
                String category,
                String notice
        ) {
                this(name, description, capacity, visibility, password, category, notice, null);
        }
}