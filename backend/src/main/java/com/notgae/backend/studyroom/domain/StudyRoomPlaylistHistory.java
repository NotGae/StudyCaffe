package com.notgae.backend.studyroom.domain;

import com.notgae.backend.member.domain.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "study_room_playlist_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRoomPlaylistHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 해당 영상이 신청되었던 스터디룸
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private StudyRoom room;

    // 활성 대기열에 존재하던 원본 항목 ID
    @Column(
            name = "original_item_id",
            nullable = false,
            unique = true
    )
    private Long originalItemId;

    // 영상 신청자
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by_id", nullable = false)
    private Member requestedBy;

    @Column(name = "video_id", nullable = false, length = 20)
    private String videoId;

    @Column(name = "video_title", length = 255)
    private String videoTitle;

    @Column(name = "channel_title", length = 255)
    private String channelTitle;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "final_status", nullable = false, length = 20)
    private StudyRoomQueueFinalStatus finalStatus;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at", nullable = false)
    private Instant finishedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "cancellation_reason", length = 20)
    private String cancellationReason;

    private StudyRoomPlaylistHistory(
            StudyRoomPlaylistItem item,
            StudyRoomQueueFinalStatus finalStatus,
            Instant finishedAt,
            String failureReason
    ) {
        Objects.requireNonNull(item, "영상 항목이 필요합니다.");
        Objects.requireNonNull(finalStatus, "종료 상태가 필요합니다.");
        Objects.requireNonNull(finishedAt, "종료 시각이 필요합니다.");

        if (item.getId() == null) {
            throw new IllegalArgumentException(
                    "저장되지 않은 영상은 이력으로 전환할 수 없습니다."
            );
        }

        StudyRoomQueueStatus queueStatus = item.getQueueStatus();

        if (queueStatus == null) {
            throw new IllegalStateException(
                    "영상 대기열 상태가 없습니다."
            );
        }

        // 완료와 건너뛰기는 실제 재생 대상으로 선택된 영상만 가능
        if ((finalStatus == StudyRoomQueueFinalStatus.COMPLETED
                || finalStatus == StudyRoomQueueFinalStatus.SKIPPED)
                && queueStatus != StudyRoomQueueStatus.PLAYING) {
            throw new IllegalStateException(
                    "재생 중인 영상만 완료 또는 건너뛰기 처리할 수 있습니다."
            );
        }

        // FAILED는 대기 중 또는 재생 중 발생할 수 있음
        if (finalStatus == StudyRoomQueueFinalStatus.FAILED) {
            if (failureReason == null || failureReason.isBlank()) {
                throw new IllegalArgumentException(
                        "재생 실패 사유가 필요합니다."
                );
            }

            if (failureReason.length() > 500) {
                throw new IllegalArgumentException(
                        "실패 사유가 너무 깁니다."
                );
            }
        } else if (failureReason != null) {
            throw new IllegalArgumentException(
                    "실패 이력이 아닌 경우 실패 사유를 저장할 수 없습니다."
            );
        }

        Instant requestedAt = Objects.requireNonNull(
                item.getCreatedAt(),
                "영상 신청 시각이 필요합니다."
        );

        if (finishedAt.isBefore(requestedAt)) {
            throw new IllegalArgumentException(
                    "종료 시각이 신청 시각보다 빠를 수 없습니다."
            );
        }

        if (item.getStartedAt() != null
                && finishedAt.isBefore(item.getStartedAt())) {
            throw new IllegalArgumentException(
                    "종료 시각이 재생 시작 시각보다 빠를 수 없습니다."
            );
        }

        this.room = Objects.requireNonNull(item.getRoom());
        this.originalItemId = item.getId();
        this.requestedBy = Objects.requireNonNull(item.getAddedBy());

        this.videoId = Objects.requireNonNull(item.getVideoId());
        this.videoTitle = item.getVideoTitle();
        this.channelTitle = item.getChannelTitle();
        this.durationMs = item.getDurationMs();

        this.finalStatus = finalStatus;
        this.requestedAt = requestedAt;
        this.startedAt = item.getStartedAt();
        this.finishedAt = finishedAt;
        this.failureReason = failureReason;
    }

    public static StudyRoomPlaylistHistory cancelledOnRoomClose(
            StudyRoomPlaylistItem item, Instant finishedAt
    ) {
        var history = new StudyRoomPlaylistHistory(item, StudyRoomQueueFinalStatus.CANCELLED, finishedAt, null);
        history.cancellationReason = "ROOM_CLOSED";
        return history;
    }

    public static StudyRoomPlaylistHistory completed(
            StudyRoomPlaylistItem item,
            Instant finishedAt
    ) {
        return new StudyRoomPlaylistHistory(
                item,
                StudyRoomQueueFinalStatus.COMPLETED,
                finishedAt,
                null
        );
    }

    public static StudyRoomPlaylistHistory skipped(
            StudyRoomPlaylistItem item,
            Instant finishedAt
    ) {
        return new StudyRoomPlaylistHistory(
                item,
                StudyRoomQueueFinalStatus.SKIPPED,
                finishedAt,
                null
        );
    }

    public static StudyRoomPlaylistHistory failed(
            StudyRoomPlaylistItem item,
            Instant finishedAt,
            String reason
    ) {
        return new StudyRoomPlaylistHistory(
                item,
                StudyRoomQueueFinalStatus.FAILED,
                finishedAt,
                reason
        );
    }
}