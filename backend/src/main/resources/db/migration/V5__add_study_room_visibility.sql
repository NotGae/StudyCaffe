
-- 기존 스터디룸은 모두 PUBLIC으로 유지
ALTER TABLE study_rooms
    ADD COLUMN visibility VARCHAR(20)
        NOT NULL DEFAULT 'PUBLIC',
    ADD COLUMN password_hash VARCHAR(255);

-- 허용되는 공개 범위
ALTER TABLE study_rooms
    ADD CONSTRAINT chk_study_rooms_visibility
        CHECK (visibility IN ('PUBLIC', 'PRIVATE'));

-- PUBLIC: 비밀번호 없음
-- PRIVATE: 비밀번호 해시 필수
ALTER TABLE study_rooms
    ADD CONSTRAINT chk_study_rooms_visibility_password
        CHECK (
            (visibility = 'PUBLIC'
                AND password_hash IS NULL)
            OR
            (visibility = 'PRIVATE'
                AND password_hash IS NOT NULL
                AND btrim(password_hash) <> '')
        );
