package com.notgae.backend.studyroom.repository;

import com.notgae.backend.studyroom.domain.StudyRoomMember;
import com.notgae.backend.studyroom.repository.projection.RoomMemberCount;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudyRoomMemberRepository
        extends JpaRepository<StudyRoomMember, Long> {

    boolean existsByRoomIdAndMemberId(
            Long roomId,
            UUID memberId
    );

    @Query("""
    SELECT rm.room.id AS roomId,
           COUNT(rm.id) AS memberCount
    FROM StudyRoomMember rm
    WHERE rm.room.id IN :roomIds
    GROUP BY rm.room.id
    """)
    List<RoomMemberCount> countMembersByRoomIds(
            @Param("roomIds") List<Long> roomIds
    );

    long countByRoomId(Long roomId);

    Optional<StudyRoomMember> findByRoomIdAndMemberId(
            Long roomId,
            UUID memberId
    );

    long deleteByRoomIdAndMemberId(
            Long roomId,
            UUID memberId
    );

    Optional<StudyRoomMember> findByMemberId(UUID memberId);

    @EntityGraph(attributePaths = {"member"})
    List<StudyRoomMember> findAllByRoomIdOrderByIdAsc(
            Long roomId
    );
}