ALTER TABLE study_rooms
    ADD COLUMN auto_playback_revision BIGINT NOT NULL DEFAULT 0;

ALTER TABLE study_rooms
    ADD CONSTRAINT ck_study_rooms_auto_playback_revision
        CHECK (auto_playback_revision >= 0);