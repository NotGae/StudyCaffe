package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomAccessRevokedEvent;
import com.notgae.backend.realtime.session.WebSocketSessionRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class StudyRoomAccessRevokedListener {

    private final WebSocketSessionRegistry sessionRegistry;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onAccessRevoked(
            StudyRoomAccessRevokedEvent event
    ) {
        sessionRegistry.closeAllForMember(
                event.memberId()
        );
    }
}
