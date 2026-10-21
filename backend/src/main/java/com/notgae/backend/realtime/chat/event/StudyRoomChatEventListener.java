package com.notgae.backend.realtime.chat.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomChatEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onChatSent(StudyRoomChatSentEvent event) {

        String destination =
                "/topic/rooms/" + event.roomId() + "/chat";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    event.message()
            );

        } catch (RuntimeException ex) {
            // DB는 이미 COMMIT된 상태이므로
            // 브로드캐스트 실패로 저장을 되돌릴 수 없다.
            log.error(
                    "채팅 브로드캐스트 실패: roomId={}, messageId={}",
                    event.roomId(),
                    event.message().id(),
                    ex
            );
        }
    }
}
