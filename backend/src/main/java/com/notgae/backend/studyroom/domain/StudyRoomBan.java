package com.notgae.backend.studyroom.domain;

import com.notgae.backend.member.domain.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(
        name = "study_room_bans",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_study_room_bans_room_member",
                columnNames = {"room_id", "member_id"}
        ),
        indexes = @Index(
                name = "idx_study_room_bans_member",
                columnList = "member_id"
        )
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRoomBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private StudyRoom room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "banned_by_id", nullable = false)
    private Member bannedBy;

    @CreatedDate
    @Column(name = "banned_at", nullable = false, updatable = false)
    private Instant bannedAt;

    private StudyRoomBan(
            StudyRoom room,
            Member member,
            Member bannedBy
    ) {
        this.room = Objects.requireNonNull(room);
        this.member = Objects.requireNonNull(member);
        this.bannedBy = Objects.requireNonNull(bannedBy);
    }

    public static StudyRoomBan of(
            StudyRoom room,
            Member member,
            Member bannedBy
    ) {
        return new StudyRoomBan(room, member, bannedBy);
    }
}