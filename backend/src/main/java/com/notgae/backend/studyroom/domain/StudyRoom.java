
package com.notgae.backend.studyroom.domain;

import com.notgae.backend.studyroom.watch.domain.StudyRoomPlayback;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackSnapshot;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStopReason;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaylistItem;

import com.notgae.backend.global.domain.BaseTimeEntity;
import com.notgae.backend.member.domain.Member;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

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

    @Column(length = 30)
    private String category;

    @Column(length = 200)
    private String notice;

    @Column(nullable = false)
    private Integer capacity = 10;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudyRoomStatus status = StudyRoomStatus.ACTIVE;

    // 신규: 공개방 / 비공개방
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudyRoomVisibility visibility =
            StudyRoomVisibility.PUBLIC;

    // 신규: 평문이 아닌 비밀번호 해시만 저장
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "watch_enabled", nullable = false)
    private boolean watchEnabled = false;

    @Column(name = "allow_guests", nullable = false)
    private boolean allowGuests = false;

    @Column(name = "auto_playback_enabled", nullable = false)
    private boolean autoPlaybackEnabled = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "playback_stop_reason", nullable = false, length = 20)
    private StudyRoomPlaybackStopReason playbackStopReason =
            StudyRoomPlaybackStopReason.NONE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "playback_item_id")
    private StudyRoomPlaylistItem playbackItem;

    @Embedded
    private StudyRoomPlayback playback =
            StudyRoomPlayback.stopped();

    @Column(name = "auto_playback_revision", nullable = false)
    private long autoPlaybackRevision = 0L;

    @Builder
    private StudyRoom(
            Member owner,
            String name,
            String description,
            String category,
            String notice,
            Integer capacity,
            StudyRoomVisibility visibility,
            String passwordHash,
            Boolean allowGuests
    ) {
        if (capacity == null || capacity < 2 || capacity > 50) {
            throw new IllegalArgumentException(
                    "스터디룸 정원은 2~50명이어야 합니다."
            );
        }

        StudyRoomVisibility resolvedVisibility =
                visibility == null
                        ? StudyRoomVisibility.PUBLIC
                        : visibility;

        validateVisibility(
                resolvedVisibility,
                passwordHash
        );

        this.owner = owner;
        this.name = name;
        this.description = description;
        this.category = normalizeOptional(category);
        this.notice = normalizeOptional(notice);
        this.capacity = capacity;
        this.visibility = resolvedVisibility;
        this.passwordHash = passwordHash;
        this.allowGuests = Boolean.TRUE.equals(allowGuests);
    }

    public void enableAutoPlayback() {

        if (!isWatchEnabled()) {
            throw new IllegalStateException(
                    "같이보기가 비활성화되어 있습니다."
            );
        }

        boolean changed =
                !this.autoPlaybackEnabled
                        || this.playbackStopReason
                        != StudyRoomPlaybackStopReason.NONE;

        this.autoPlaybackEnabled = true;
        this.playbackStopReason =
                StudyRoomPlaybackStopReason.NONE;

        if (changed) {
            this.autoPlaybackRevision =
                    Math.addExact(this.autoPlaybackRevision, 1L);
        }
    }

    public void disableAutoPlayback(
            StudyRoomPlaybackStopReason reason
    ) {

        if (reason == null
                || reason == StudyRoomPlaybackStopReason.NONE) {
            throw new IllegalArgumentException(
                    "유효한 자동재생 중지 사유가 필요합니다."
            );
        }

        boolean changed =
                this.autoPlaybackEnabled
                        || this.playbackStopReason != reason;

        this.autoPlaybackEnabled = false;
        this.playbackStopReason = reason;

        if (changed) {
            this.autoPlaybackRevision =
                    Math.addExact(this.autoPlaybackRevision, 1L);
        }
    }

    public void changePlaybackItem(
            StudyRoomPlaylistItem item
    ) {

        if (item != null
                && !java.util.Objects.equals(
                this.id,
                item.getRoom().getId()
        )) {

            throw new IllegalArgumentException(
                    "다른 스터디룸의 영상은 재생할 수 없습니다."
            );
        }

        this.playbackItem = item;
    }

    /**
     * 기존 호출부 호환용.
     *
     * 재생 중이거나 일시정지된 영상이 연결되어 있다면
     * 정확한 재생 위치를 계산할 수 있는
     * changeWatchEnabled(boolean, Instant)를 사용해야 한다.
     */
    public void changeWatchEnabled(boolean enabled) {

        if (!enabled && playback.getVideoId() != null) {
            throw new IllegalStateException(
                    "재생 영상이 존재하면 현재 시각을 전달해야 합니다."
            );
        }

        changeWatchEnabled(enabled, Instant.EPOCH);
    }

    /**
     * 같이보기 설정 변경.
     *
     * OFF:
     * - 현재 PLAYING이면 PAUSED로 전환
     * - 자동재생 비활성화
     * - 현재 영상과 playbackItem 보존
     *
     * ON:
     * - 같이보기만 활성화
     * - 자동재생이나 영상 재생은 자동 재개하지 않음
     */
    public void changeWatchEnabled(
            boolean enabled,
            Instant now
    ) {
        requireNonNull(now, "now");

        if (this.status != StudyRoomStatus.ACTIVE) {
            throw new IllegalStateException(
                    "폐쇄된 스터디룸에서는 같이보기 설정을 변경할 수 없습니다."
            );
        }

        if (!enabled) {

            StudyRoomPlaybackStatus currentStatus =
                    playbackSnapshot(now).status();

            boolean wasPlaying =
                    currentStatus == StudyRoomPlaybackStatus.PLAYING;

            if (wasPlaying) {
                // 현재 위치를 계산하여 PAUSED로 고정한다.
                // watchEnabled를 false로 변경하기 전에 수행.
                playback.pause(now);
            }

            if (this.autoPlaybackEnabled || wasPlaying) {
                // 현재 영상은 제거하지 않으며
                // 자동 진행만 중지한다.
                disableAutoPlayback(
                        StudyRoomPlaybackStopReason.MANUAL
                );
            }
        }

        this.watchEnabled = enabled;
    }

    public void update(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void update(String name, String description, String category, String notice) {
        update(name, description, category, notice, null);
    }

    public void update(String name, String description, String category, String notice, Boolean allowGuests) {
        this.name = name;
        this.description = description;
        this.category = normalizeOptional(category);
        this.notice = normalizeOptional(notice);
        if (allowGuests != null) {
            this.allowGuests = allowGuests;
        }
    }

    private static String normalizeOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // 향후 방장 공개 범위 변경 API에서 사용
    public void changeVisibility(
            StudyRoomVisibility visibility,
            String passwordHash
    ) {
        validateVisibility(visibility, passwordHash);

        this.visibility = visibility;
        this.passwordHash = passwordHash;
    }

    public void changePassword(String newPasswordHash) {

        if (!isPrivate()) {
            throw new IllegalStateException(
                    "비공개 스터디룸에서만 비밀번호를 변경할 수 있습니다."
            );
        }

        validateVisibility(
                StudyRoomVisibility.PRIVATE,
                newPasswordHash
        );

        this.passwordHash = newPasswordHash;
    }

    private void validateVisibility(
            StudyRoomVisibility visibility,
            String passwordHash
    ) {
        if (visibility == null) {
            throw new IllegalArgumentException(
                    "스터디룸 공개 범위가 필요합니다."
            );
        }

        if (visibility == StudyRoomVisibility.PRIVATE
                && (passwordHash == null
                || passwordHash.isBlank())) {
            throw new IllegalArgumentException(
                    "비공개방에는 비밀번호 해시가 필요합니다."
            );
        }

        if (visibility == StudyRoomVisibility.PUBLIC
                && passwordHash != null) {
            throw new IllegalArgumentException(
                    "공개방에는 비밀번호를 설정할 수 없습니다."
            );
        }
    }

    public void close() {
        if (this.status == StudyRoomStatus.CLOSED) {
            throw new IllegalStateException(
                    "이미 폐쇄된 스터디룸입니다."
            );
        }

        playback.stop();
        this.playbackItem = null;
        if (autoPlaybackEnabled) {
            disableAutoPlayback(StudyRoomPlaybackStopReason.MANUAL);
        }
        this.status = StudyRoomStatus.CLOSED;
    }

    public boolean isPublic () {
        return this.visibility == StudyRoomVisibility.PUBLIC;
    }
    public boolean isPrivate() {
        return this.visibility == StudyRoomVisibility.PRIVATE;
    }
    public boolean isOwner(UUID id) {
        return this.getOwner().getId().equals(id);
    }
    public StudyRoomPlaybackSnapshot playbackSnapshot(
            Instant now
    ) {
        return playback.snapshot(this.id, now);
    }

    public void startPlayback(
            String videoId,
            long startPositionMs,
            Instant now
    ) {
        validatePlaybackAvailable();
        playback.play(videoId, startPositionMs, now);
    }

    public void pausePlayback(Instant now) {
        validatePlaybackAvailable();
        playback.pause(now);
    }

    public void resumePlayback(Instant now) {
        validatePlaybackAvailable();
        playback.resume(now);
    }

    public void seekPlayback(
            long positionMs,
            Instant now
    ) {
        validatePlaybackAvailable();
        playback.seek(positionMs, now);
    }

    public void stopPlayback() {
        playback.stop();
    }

    private void validatePlaybackAvailable() {

        if (this.status != StudyRoomStatus.ACTIVE) {
            throw new IllegalStateException(
                    "폐쇄된 방에서는 재생을 제어할 수 없습니다."
            );
        }

        if (!this.watchEnabled) {
            throw new IllegalStateException(
                    "같이보기가 비활성화되어 있습니다."
            );
        }
    }

    public boolean stopPlaybackIfVideo(String videoId) {

        if (videoId == null
                || !videoId.equals(playback.getVideoId())) {
            return false;
        }

        playback.stop();
        return true;
    }

    public long playbackRevision() {
        return playback.getRevision();
    }

    public boolean pauseForOwnerOffline(Instant now) {

        requireNonNull(now, "now");

        if (this.status != StudyRoomStatus.ACTIVE) {
            return false;
        }

        boolean wasPlaying =
                playbackSnapshot(now).status()
                        == StudyRoomPlaybackStatus.PLAYING;

        boolean wasAutoEnabled = this.autoPlaybackEnabled;

        // 이미 중단된 상태라면 중복 처리하지 않는다.
        if (!wasPlaying && !wasAutoEnabled) {
            return false;
        }

        if (wasPlaying) {
            // 기존 StudyRoomPlayback이
            // 현재 위치 계산 및 revision 증가를 담당
            pausePlayback(now);
        }

        // 이미 존재하는 메서드 재사용
        disableAutoPlayback(
                StudyRoomPlaybackStopReason.OWNER_OFFLINE
        );

        return true;
    }

    /**
     * 서버 재시작 후 남아 있는 재생 상태를 안전하게 복구한다.
     *
     * PLAYING -> PAUSED
     * 자동재생 OFF
     * playbackItem 및 FIFO 대기열 유지
     *
     * 재생 위치는 서버 복구 시각이 아닌
     * 마지막 저장된 기준 위치로 고정한다.
     *
     * @return 실제 상태 변경 여부
     */
    public boolean recoverAfterServerRestart(Instant now) {

        requireNonNull(now, "now");

        if (this.status != StudyRoomStatus.ACTIVE) {
            return false;
        }

        StudyRoomPlaybackSnapshot snapshot =
                playbackSnapshot(now);

        boolean wasPlaying =
                snapshot.status() == StudyRoomPlaybackStatus.PLAYING;

        boolean wasAutoEnabled = this.autoPlaybackEnabled;

        if (!wasPlaying && !wasAutoEnabled) {
            return false;
        }

        if (wasPlaying) {

            Instant persistedAnchor = snapshot.anchorAt();

            if (persistedAnchor == null) {
                throw new IllegalStateException(
                        "PLAYING 상태에 재생 기준 시각이 없습니다."
                );
            }

            /*
             * 현재 시각이 아닌 저장된 anchorAt을 사용한다.
             *
             * 기존 StudyRoomPlayback.pause()가
             * anchorAt부터의 경과 시간을 더하는 구조이므로,
             * 동일 anchorAt을 전달하면 경과 시간 0으로 계산되어
             * 기존 basePositionMs가 유지된다.
             */
            pausePlayback(persistedAnchor);
        }

        disableAutoPlayback(
                StudyRoomPlaybackStopReason.OWNER_OFFLINE
        );

        return true;
    }
}
