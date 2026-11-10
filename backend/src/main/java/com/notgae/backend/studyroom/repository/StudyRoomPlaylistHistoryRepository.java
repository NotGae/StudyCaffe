package com.notgae.backend.studyroom.repository;

import com.notgae.backend.studyroom.domain.StudyRoomPlaylistHistory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudyRoomPlaylistHistoryRepository
        extends JpaRepository<StudyRoomPlaylistHistory, Long> {

    // 원본 대기열 항목의 종료 이력 조회
    Optional<StudyRoomPlaylistHistory> findByOriginalItemId(
            Long originalItemId
    );

    // 특정 영상이 이미 종료 처리되었는지 확인
    boolean existsByOriginalItemId(
            Long originalItemId
    );

    // 스터디룸의 재생 이력 조회 (최신순)
    Page<StudyRoomPlaylistHistory>
    findByRoom_IdOrderByFinishedAtDescIdDesc(
            Long roomId,
            Pageable pageable
    );
}