
-- 회원당 스터디룸 소속 최대 1개 제한
-- PostgreSQL / Flyway V3

-- 1. 기존 데이터에 중복 가입자가 있으면 마이그레이션 중단
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM study_room_members
        GROUP BY member_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'V3 migration aborted: members with multiple study room memberships exist';
    END IF;
END
$$;

-- 2. 회원당 하나의 스터디룸에만 가입 가능
ALTER TABLE study_room_members
    ADD CONSTRAINT uk_study_room_members_member
    UNIQUE (member_id);

-- 3. 기존 일반 인덱스 제거
-- UNIQUE 제약이 member_id에 대한 B-tree 인덱스를 생성하므로 중복 인덱스 불필요
DROP INDEX IF EXISTS idx_study_room_members_member;
