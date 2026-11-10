package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomWatchSettingsChangedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomPlaylistEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onPlaylistChanged(
            StudyRoomPlaylistChangedEvent event
    ) {
        String destination =
                "/topic/rooms/" + event.roomId() + "/playlist";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    new PlaylistChangedMessage(
                            event.roomId(),
                            "PLAYLIST_CHANGED"
                    )
            );
        } catch (RuntimeException ex) {
            // DB는 이미 COMMIT된 상태.
            // 메시지 전송 실패는 기록하고
            // 클라이언트 재연결 시 REST로 복구한다.
            log.warn(
                    "Playlist notification failed: roomId={}",
                    event.roomId(),
                    ex
            );
        }
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onWatchSettingsChanged(
            StudyRoomWatchSettingsChangedEvent event
    ) {
        String destination =
                "/topic/rooms/" + event.roomId()
                        + "/watch-settings";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    new WatchSettingsChangedMessage(
                            event.roomId(),
                            "WATCH_SETTINGS_CHANGED",
                            event.watchEnabled()
                    )
            );
        } catch (RuntimeException ex) {
            log.warn(
                    "Watch settings notification failed: roomId={}",
                    event.roomId(),
                    ex
            );
        }
    }

    public record PlaylistChangedMessage(
            Long roomId,
            String type
    ) {}

    public record WatchSettingsChangedMessage(
            Long roomId,
            String type,
            boolean watchEnabled
    ) {}
}