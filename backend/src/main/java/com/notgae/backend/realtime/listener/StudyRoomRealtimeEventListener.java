package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomWatchSettingsChangedEvent;
import com.notgae.backend.realtime.session.WebSocketSessionRegistry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomRealtimeEventListener {

    private final SimpMessagingTemplate messagingTemplate;
    private final WebSocketSessionRegistry sessionRegistry;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPlaybackChanged(StudyRoomPlaybackChangedEvent event) {
        sendSafely(
                "/topic/rooms/" + event.roomId() + "/playback",
                new PlaybackChangedMessage(event.roomId(), "PLAYBACK_CHANGED", event.revision()),
                "Playback notification failed: roomId=" + event.roomId() + ", revision=" + event.revision()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPlaylistChanged(StudyRoomPlaylistChangedEvent event) {
        sendSafely(
                "/topic/rooms/" + event.roomId() + "/playlist",
                new PlaylistChangedMessage(event.roomId(), "PLAYLIST_CHANGED"),
                "Playlist notification failed: roomId=" + event.roomId()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWatchSettingsChanged(StudyRoomWatchSettingsChangedEvent event) {
        sendSafely(
                "/topic/rooms/" + event.roomId() + "/watch-settings",
                new WatchSettingsChangedMessage(event.roomId(), "WATCH_SETTINGS_CHANGED", event.watchEnabled()),
                "Watch settings notification failed: roomId=" + event.roomId()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSettingsChanged(StudyRoomAutoPlaybackSettingsChangedEvent event) {
        sendSafely(
                "/topic/rooms/" + event.roomId() + "/auto-playback",
                new SettingsChangedMessage(event.roomId(), "AUTO_PLAYBACK_SETTINGS_CHANGED"),
                "Auto-playback settings notification failed: roomId=" + event.roomId()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRosterChanged(StudyRoomRosterChangedEvent event) {
        sendSafely(
                "/topic/rooms/" + event.roomId() + "/members",
                new RosterChangedMessage(event.roomId(), "ROSTER_CHANGED"),
                "스터디룸 참가자 변경 알림 전송 실패: roomId=" + event.roomId()
        );
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAccessRevoked(StudyRoomAccessRevokedEvent event) {
        sessionRegistry.closeAllForMember(event.memberId());
    }

    private void sendSafely(String destination, Object payload, String warnMessage) {
        try {
            messagingTemplate.convertAndSend(destination, payload);
        } catch (RuntimeException ex) {
            log.warn(warnMessage, ex);
        }
    }

    public record PlaybackChangedMessage(Long roomId, String type, long revision) {}

    public record PlaylistChangedMessage(Long roomId, String type) {}

    public record WatchSettingsChangedMessage(Long roomId, String type, boolean watchEnabled) {}

    public record SettingsChangedMessage(Long roomId, String type) {}

    public record RosterChangedMessage(Long roomId, String type) {}
}
