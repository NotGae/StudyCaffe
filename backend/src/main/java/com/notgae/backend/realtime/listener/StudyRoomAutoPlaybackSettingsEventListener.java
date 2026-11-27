package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomAutoPlaybackSettingsEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onSettingsChanged(
            StudyRoomAutoPlaybackSettingsChangedEvent event
    ) {
        String destination =
                "/topic/rooms/" + event.roomId() + "/auto-playback";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    new SettingsChangedMessage(
                            event.roomId(),
                            "AUTO_PLAYBACK_SETTINGS_CHANGED"
                    )
            );
        } catch (RuntimeException ex) {
            log.warn(
                    "Auto-playback settings notification failed: roomId={}",
                    event.roomId(),
                    ex
            );
        }
    }

    public record SettingsChangedMessage(
            Long roomId,
            String type
    ) {}
}