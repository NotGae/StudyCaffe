package com.notgae.backend.studyroom.repository;

import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;

import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudyRoomPlaylistItemRepository
        extends JpaRepository<StudyRoomPlaylistItem, Long> {

    // 방에 등록된 영상 전체를 재생 순서대로 조회
    List<StudyRoomPlaylistItem>
    findByRoom_IdOrderBySortOrderAscIdAsc(Long roomId);

    // 같은 방의 중복 영상 확인
    boolean existsByRoom_IdAndVideoId(
            Long roomId,
            String videoId
    );

    // 특정 방에 속한 재생목록 항목인지 확인
    Optional<StudyRoomPlaylistItem> findByIdAndRoom_Id(
            Long itemId,
            Long roomId
    );

    // 다음 영상 순서 계산에 사용
    // 비어 있는 재생목록이라면 null 반환
    @Query("""
            SELECT MAX(item.sortOrder)
            FROM StudyRoomPlaylistItem item
            WHERE item.room.id = :roomId
            """)
    Long findMaxSortOrderByRoomId(
            @Param("roomId") Long roomId
    );

    // ========================================
    // 8-6: FIFO 자동 대기열
    // ========================================

    // 가장 먼저 재생할 QUEUED 영상
    Optional<StudyRoomPlaylistItem>
    findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
            Long roomId,
            StudyRoomQueueStatus queueStatus
    );

    // 대기 중인 영상 목록
    List<StudyRoomPlaylistItem>
    findByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
            Long roomId,
            StudyRoomQueueStatus queueStatus
    );

    // 활성 대기열 전체 개수 (QUEUED + PLAYING)
    long countByRoom_Id(Long roomId);

    // 특정 회원의 활성 신청 개수
    long countByRoom_IdAndAddedBy_Id(
            Long roomId,
            UUID memberId
    );
}