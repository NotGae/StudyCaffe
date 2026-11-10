package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomRosterChangedEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onRosterChanged(
            StudyRoomRosterChangedEvent event
    ) {
        String destination =
                "/topic/rooms/" + event.roomId() + "/members";

        RosterChangedMessage message =
                new RosterChangedMessage(
                        event.roomId(),
                        "ROSTER_CHANGED"
                );

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    message
            );
        } catch (RuntimeException ex) {
            // DB 커밋은 이미 완료된 상태.
            // 알림 실패가 REST 요청의 실패로 보이지 않도록 처리.
            log.warn(
                    "스터디룸 참가자 변경 알림 전송 실패: roomId={}",
                    event.roomId(),
                    ex
            );
        }
    }

    public record RosterChangedMessage(
            Long roomId,
            String type
    ) {
    }
}