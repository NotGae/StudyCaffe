ALTER TABLE study_rooms
    ADD COLUMN playback_status VARCHAR(16)
        NOT NULL DEFAULT 'STOPPED',
    ADD COLUMN playback_video_id VARCHAR(11),
    ADD COLUMN playback_position_ms BIGINT
        NOT NULL DEFAULT 0,
    ADD COLUMN playback_anchor_at TIMESTAMPTZ,
    ADD COLUMN playback_revision BIGINT
        NOT NULL DEFAULT 0;

ALTER TABLE study_rooms
    ADD CONSTRAINT chk_room_playback_position
        CHECK (playback_position_ms >= 0),

    ADD CONSTRAINT chk_room_playback_revision
        CHECK (playback_revision >= 0),

    ADD CONSTRAINT chk_room_playback_video_id
        CHECK (
            playback_video_id IS NULL
            OR playback_video_id ~ '^[A-Za-z0-9_-]{11}$'
        ),

    ADD CONSTRAINT chk_room_playback_state
        CHECK (
            (
                playback_status = 'STOPPED'
                AND playback_video_id IS NULL
                AND playback_position_ms = 0
                AND playback_anchor_at IS NULL
            )
            OR (
                playback_status = 'PAUSED'
                AND playback_video_id IS NOT NULL
                AND playback_anchor_at IS NULL
            )
            OR (
                playback_status = 'PLAYING'
                AND playback_video_id IS NOT NULL
                AND playback_anchor_at IS NOT NULL
            )
        );