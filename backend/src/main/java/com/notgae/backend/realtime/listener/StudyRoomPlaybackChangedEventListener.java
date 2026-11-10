package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomPlaybackChangedEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onPlaybackChanged(
            StudyRoomPlaybackChangedEvent event
    ) {
        String destination =
                "/topic/rooms/" + event.roomId() + "/playback";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    new PlaybackChangedMessage(
                            event.roomId(),
                            "PLAYBACK_CHANGED",
                            event.revision()
                    )
            );

        } catch (RuntimeException ex) {
            log.warn(
                    "Playback notification failed: roomId={}, revision={}",
                    event.roomId(),
                    event.revision(),
                    ex
            );
        }
    }

    public record PlaybackChangedMessage(
            Long roomId,
            String type,
            long revision
    ) {}
}