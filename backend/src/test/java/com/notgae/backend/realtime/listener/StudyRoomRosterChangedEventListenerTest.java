package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomRosterChangedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StudyRoomRosterChangedEventListenerTest {

    @Mock SimpMessagingTemplate messagingTemplate;
    @InjectMocks StudyRoomRosterChangedEventListener listener;

    @Test
    void sendsRosterChangedNotification() {
        listener.onRosterChanged(new StudyRoomRosterChangedEvent(3L));
        verify(messagingTemplate).convertAndSend(
                "/topic/rooms/3/members",
                new StudyRoomRosterChangedEventListener.RosterChangedMessage(
                        3L, "ROSTER_CHANGED"
                )
        );
    }
}
