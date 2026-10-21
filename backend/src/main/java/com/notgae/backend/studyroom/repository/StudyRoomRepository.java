package com.notgae.backend.studyroom.repository;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudyRoomRepository
        extends JpaRepository<StudyRoom, Long> {

    Page<StudyRoom> findByStatus(
            StudyRoomStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM StudyRoom r
            WHERE r.id = :roomId
            """)
    Optional<StudyRoom> findByIdForUpdate(
            @Param("roomId") Long roomId
    );
}