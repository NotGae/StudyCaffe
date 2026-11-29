package com.notgae.backend.realtime.chat;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.realtime.chat.controller.StudyRoomChatController;
import com.notgae.backend.realtime.chat.dto.StudyRoomReactionMessage;
import com.notgae.backend.realtime.chat.dto.StudyRoomReactionRequest;
import com.notgae.backend.realtime.chat.service.StudyRoomChatService;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studysession.domain.StudySession;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StudyRoomReactionUnitTest {

    @Test
    void sendReactionBroadcastsAllowedEmojiAfterMembershipChecks() {
        StudyRoomChatService chatService = mock(StudyRoomChatService.class);
        StudyRoomAuthorizationService authService = mock(StudyRoomAuthorizationService.class);
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        StudyRoomChatController controller = new StudyRoomChatController(chatService, authService, template);

        UUID senderId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        var principal = auth(senderId);

        controller.sendReaction(7L, new StudyRoomReactionRequest(targetId, "☕"), principal);

        verify(authService).verifyMembership(senderId, 7L);
        verify(authService).verifyMembership(targetId, 7L);
        verify(template).convertAndSend(
                "/topic/rooms/7/reactions",
                new StudyRoomReactionMessage(7L, senderId, targetId, "☕")
        );
    }

    @Test
    void sendReactionIgnoresDisallowedEmojiAndSelfReaction() {
        StudyRoomChatService chatService = mock(StudyRoomChatService.class);
        StudyRoomAuthorizationService authService = mock(StudyRoomAuthorizationService.class);
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        StudyRoomChatController controller = new StudyRoomChatController(chatService, authService, template);

        UUID senderId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        var principal = auth(senderId);

        controller.sendReaction(7L, new StudyRoomReactionRequest(targetId, "🎉"), principal);
        controller.sendReaction(7L, new StudyRoomReactionRequest(senderId, "🔥"), principal);

        verifyNoInteractions(authService, template);
    }

    @Test
    void roomMetadataAndSessionSubjectNormalizeBlanksToNull() {
        Member owner = mock(Member.class);

        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name("Room")
                .description("Desc")
                .category("  개발  ")
                .notice("   ")
                .capacity(10)
                .build();

        assertThat(room.getCategory()).isEqualTo("개발");
        assertThat(room.getNotice()).isNull();

        room.update("Room2", "Desc2", "", "  50분 집중!  ");
        assertThat(room.getCategory()).isNull();
        assertThat(room.getNotice()).isEqualTo("50분 집중!");

        StudySession session = StudySession.builder()
                .member(owner)
                .room(room)
                .now(Instant.parse("2026-11-29T10:00:00Z"))
                .subject("  알고리즘  ")
                .build();
        assertThat(session.getSubject()).isEqualTo("알고리즘");
    }

    private UsernamePasswordAuthenticationToken auth(UUID memberId) {
        CustomOAuth2User user = new CustomOAuth2User(
                memberId,
                Map.of("sub", "sub-" + memberId),
                List.of()
        );
        return new UsernamePasswordAuthenticationToken(user, null, List.of());
    }
}
