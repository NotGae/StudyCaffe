package com.notgae.backend.studysession.repository;

import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudySessionRepository
        extends JpaRepository<StudySession, Long> {

    Optional<StudySession> findByMemberIdAndStatusIn(
            UUID memberId,
            Collection<StudySessionStatus> statuses
    );

    boolean existsByMemberIdAndStatusIn(
            UUID memberId,
            Collection<StudySessionStatus> statuses
    );

    @EntityGraph(attributePaths = {"member", "room"})
    Page<StudySession> findByMemberIdAndStatus(
            UUID memberId,
            StudySessionStatus status,
            Pageable pageable
    );

    @Query("""
    SELECT s
    FROM StudySession s
    JOIN FETCH s.member
    WHERE s.room.id = :roomId
      AND s.status IN :statuses
    """)
    List<StudySession> findActiveByRoomId(
            @Param("roomId") Long roomId,
            @Param("statuses") Collection<StudySessionStatus> statuses
    );
}