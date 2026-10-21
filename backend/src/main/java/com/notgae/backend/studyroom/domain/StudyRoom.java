package com.notgae.backend.studyroom.domain;

import com.notgae.backend.global.domain.BaseTimeEntity;
import com.notgae.backend.member.domain.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "study_rooms",
        indexes = {
                @Index(
                        name = "idx_study_rooms_owner",
                        columnList = "owner_id"
                ),
                @Index(
                        name = "idx_study_rooms_status_created",
                        columnList = "status, created_at"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRoom extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private Member owner;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Integer capacity = 10;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudyRoomStatus status = StudyRoomStatus.ACTIVE;

    @Builder
    private StudyRoom(
            Member owner,
            String name,
            String description,
            Integer capacity
    ) {
        if (capacity == null || capacity < 2 || capacity > 50) {
            throw new IllegalArgumentException(
                    "스터디룸 정원은 2~50명이어야 합니다."
            );
        }

        this.owner = owner;
        this.name = name;
        this.description = description;
        this.capacity = capacity;
    }

    public void update(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void close() {
        if (this.status == StudyRoomStatus.CLOSED) {
            throw new IllegalStateException("이미 폐쇄된 스터디룸입니다.");
        }

        this.status = StudyRoomStatus.CLOSED;
    }
}
