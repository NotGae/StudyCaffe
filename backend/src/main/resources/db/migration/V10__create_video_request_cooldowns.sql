-- =============================================
-- Video request cooldown tracking
-- =============================================

CREATE TABLE study_room_video_request_cooldowns (

    room_id BIGINT NOT NULL
        REFERENCES study_rooms(id)
        ON DELETE CASCADE,

    member_id UUID NOT NULL
        REFERENCES members(id)
        ON DELETE CASCADE,

    last_accepted_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_video_request_cooldowns
        PRIMARY KEY (room_id, member_id)
);