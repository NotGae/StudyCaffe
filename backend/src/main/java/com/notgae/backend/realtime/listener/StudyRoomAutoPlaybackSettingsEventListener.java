package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;

import lombok.RequiredArgsConstructor;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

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
        messagingTemplate.convertAndSend(
                "/topic/rooms/" + event.roomId() + "/auto-playback",
                new SettingsChangedMessage(
                        event.roomId(),
                        "AUTO_PLAYBACK_SETTINGS_CHANGED"
                )
        );
    }

    public record SettingsChangedMessage(
            Long roomId,
            String type
    ) {}
}