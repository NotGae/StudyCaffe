ALTER TABLE study_room_playlist_history
    ADD COLUMN cancellation_reason VARCHAR(20),
    DROP CONSTRAINT chk_playlist_history_status,
    ADD CONSTRAINT chk_playlist_history_status
        CHECK (final_status IN ('COMPLETED', 'SKIPPED', 'FAILED', 'CANCELLED')),
    ADD CONSTRAINT chk_playlist_history_cancellation
        CHECK ((final_status = 'CANCELLED' AND cancellation_reason IS NOT NULL
                AND cancellation_reason = 'ROOM_CLOSED')
            OR (final_status <> 'CANCELLED' AND cancellation_reason IS NULL));
