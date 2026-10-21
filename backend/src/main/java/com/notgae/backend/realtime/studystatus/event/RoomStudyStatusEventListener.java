package com.notgae.backend.realtime.studystatus.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoomStudyStatusEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onStatusChanged(
            RoomStudyStatusChangedEvent event
    ) {

        String destination =
                "/topic/rooms/" + event.roomId() + "/study-status";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    event
            );

        } catch (RuntimeException ex) {
            log.error(
                    "공부 상태 브로드캐스트 실패: roomId={}, memberId={}",
                    event.roomId(),
                    event.member().memberId(),
                    ex
            );
        }
    }
}