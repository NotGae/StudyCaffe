package com.notgae.backend.studyroom.domain;

import com.notgae.backend.global.domain.BaseTimeEntity;
import com.notgae.backend.member.domain.Member;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.regex.Pattern;

@Entity
@Table(
        name = "study_room_playlist_items",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_room_playlist_video",
                        columnNames = {
                                "room_id",
                                "video_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_room_playlist_sort_order",
                        columnNames = {
                                "room_id",
                                "sort_order"
                        }
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRoomPlaylistItem extends BaseTimeEntity {

    private static final Pattern VIDEO_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{11}$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "room_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_room_playlist_room"
            )
    )
    private StudyRoom room;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "added_by",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_room_playlist_added_by"
            )
    )
    private Member addedBy;

    @Column(
            name = "video_id",
            nullable = false,
            length = 11
    )
    private String videoId;

    @Column(
            name = "sort_order",
            nullable = false
    )
    private long sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "queue_status", nullable = false, length = 20)
    private StudyRoomQueueStatus queueStatus =
            StudyRoomQueueStatus.QUEUED;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "video_title", length = 255)
    private String videoTitle;

    @Column(name = "channel_title", length = 255)
    private String channelTitle;

    @Column(name = "started_at")
    private Instant startedAt;

    private StudyRoomPlaylistItem(
            StudyRoom room,
            Member addedBy,
            String videoId,
            long sortOrder
    ) {
        this.room = room;
        this.addedBy = addedBy;
        this.videoId = videoId;
        this.sortOrder = sortOrder;
    }

    public static StudyRoomPlaylistItem of(
            StudyRoom room,
            Member addedBy,
            String videoId,
            long sortOrder
    ) {

        if (room == null || addedBy == null) {
            throw new IllegalArgumentException(
                    "스터디룸과 등록자는 필수입니다."
            );
        }

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new IllegalStateException(
                    "활성화된 스터디룸에만 영상을 추가할 수 있습니다."
            );
        }

        // 핵심 정책: 방장도 OFF일 때 추가 불가
        if (!room.isWatchEnabled()) {
            throw new IllegalStateException(
                    "같이보기가 비활성화되어 영상을 추가할 수 없습니다."
            );
        }

        if (videoId == null
                || !VIDEO_ID_PATTERN.matcher(videoId).matches()) {
            throw new IllegalArgumentException(
                    "올바르지 않은 YouTube videoId입니다."
            );
        }

        if (sortOrder < 0) {
            throw new IllegalArgumentException(
                    "재생목록 순서는 0 이상이어야 합니다."
            );
        }

        return new StudyRoomPlaylistItem(
                room,
                addedBy,
                videoId,
                sortOrder
        );
    }

    // 7-3 순서 변경 API에서 사용
    public void changeSortOrder(long newSortOrder) {

        if (newSortOrder < 0) {
            throw new IllegalArgumentException(
                    "재생목록 순서는 0 이상이어야 합니다."
            );
        }

        this.sortOrder = newSortOrder;
    }

    public void setValidatedMetadata(
            long durationMs,
            String title,
            String channelTitle
    ) {

        if (this.queueStatus != StudyRoomQueueStatus.QUEUED) {
            throw new IllegalStateException(
                    "대기 중인 영상만 메타데이터를 변경할 수 있습니다."
            );
        }

        if (durationMs <= 0) {
            throw new IllegalArgumentException(
                    "영상 길이는 양수여야 합니다."
            );
        }

        if (title == null || title.isBlank()
                || title.length() > 255) {
            throw new IllegalArgumentException(
                    "영상 제목이 유효하지 않습니다."
            );
        }

        if (channelTitle != null
                && channelTitle.length() > 255) {
            throw new IllegalArgumentException(
                    "채널명이 너무 깁니다."
            );
        }

        this.durationMs = durationMs;
        this.videoTitle = title;
        this.channelTitle = channelTitle;
    }

    public void markPlaying(Instant now) {

        if (this.queueStatus != StudyRoomQueueStatus.QUEUED) {
            throw new IllegalStateException(
                    "이미 재생 대상으로 선택된 영상입니다."
            );
        }

        if (durationMs == null || durationMs <= 0) {
            throw new IllegalStateException(
                    "영상 메타데이터 검증이 필요합니다."
            );
        }

        this.queueStatus = StudyRoomQueueStatus.PLAYING;
        this.startedAt =
                java.util.Objects.requireNonNull(now);
    }
}