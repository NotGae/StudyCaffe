package com.notgae.backend.realtime.chat.repository;

import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudyRoomChatMessageRepository
        extends JpaRepository<StudyRoomChatMessage, Long> {

    // 기존 메서드 - 기존 테스트와의 호환성을 위해 유지
    List<StudyRoomChatMessage>
    findTop50ByRoomIdOrderByIdDesc(Long roomId);

    // 첫 번째 페이지: 최신 메시지부터 조회
    @Query("""
        SELECT cm
        FROM StudyRoomChatMessage cm
        JOIN FETCH cm.sender
        JOIN FETCH cm.room
        WHERE cm.room.id = :roomId
        ORDER BY cm.id DESC
        """)
    List<StudyRoomChatMessage> findLatestByRoomId(
            @Param("roomId") Long roomId,
            Pageable pageable
    );

    // 두 번째 페이지부터: 커서보다 작은 ID 조회
    @Query("""
        SELECT cm
        FROM StudyRoomChatMessage cm
        JOIN FETCH cm.sender
        JOIN FETCH cm.room
        WHERE cm.room.id = :roomId
          AND cm.id < :cursor
        ORDER BY cm.id DESC
        """)
    List<StudyRoomChatMessage> findBeforeCursor(
            @Param("roomId") Long roomId,
            @Param("cursor") Long cursor,
            Pageable pageable
    );
}
