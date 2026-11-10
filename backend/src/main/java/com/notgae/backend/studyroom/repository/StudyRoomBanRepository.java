package com.notgae.backend.studyroom.repository;

import com.notgae.backend.studyroom.domain.StudyRoomBan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudyRoomBanRepository
        extends JpaRepository<StudyRoomBan, Long> {

    boolean existsByRoom_IdAndMember_Id(
            Long roomId,
            UUID memberId
    );

    Optional<StudyRoomBan> findByRoom_IdAndMember_Id(
            Long roomId,
            UUID memberId
    );

    @Query("""
            SELECT b
            FROM StudyRoomBan b
            JOIN FETCH b.member
            WHERE b.room.id = :roomId
            ORDER BY b.bannedAt DESC, b.id DESC
            """)
    List<StudyRoomBan> findAllForRoom(
            @Param("roomId") Long roomId
    );
}